package dev.keybar.cover

import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import java.io.FileDescriptor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread
import kotlin.system.exitProcess

/**
 * Shizuku が shell 権限で動かす側。/dev/uhid に USB キーボードを 1 台登録し、つないだ状態だけを作る。
 * キー入力は一切送らない。このプロセスが終わればカーネルが自動で取り外す。
 */
class HidService : IHidService.Stub() {
    private var device: Device? = null
    private var motionBlocked = false

    @Synchronized
    override fun connect(): Boolean {
        if (device?.alive == true) return false
        blockMotion(true)   // つないだ瞬間に見張りが始まるので、先に止める
        device = try {
            Device()
        } catch (e: ErrnoException) {
            blockMotion(false)
            throw IllegalStateException(e.message)   // Binder 越しに渡せる例外にする
        }
        return true
    }

    /**
     * Samsung キーボードにだけ、動きのセンサーを届かなくする。
     * 物理キーボードの接続中に端末の動きを感知すると、「画面キーボードを表示」がオフでも次の入力欄で
     * 全部のキーを出し、つなぎ直すまで戻らないため。Samsung キーボードがない端末では何も起きない。
     */
    private fun blockMotion(block: Boolean) {
        if (motionBlocked == block) return
        motionBlocked = block
        if (block) run("cmd", "sensorservice", "set-uid-state", SAMSUNG_KEYBOARD, "idle")
        else run("cmd", "sensorservice", "reset-uid-state", SAMSUNG_KEYBOARD)
    }

    /**
     * 端末の「物理キーボード」→「画面キーボードを表示」をオフにする。
     * Z Flip7 では、表示がオフのままでも効いていないことがあり、オンにしてから戻すと効き直した。
     */
    override fun hideScreenKeyboard() {
        putSetting("1")
        Thread.sleep(300)
        putSetting("0")
    }

    private fun putSetting(value: String) {
        val exit = run("settings", "put", "secure", "show_ime_with_hard_keyboard", value)
        check(exit == 0) { "settings exited with $exit" }
    }

    private fun run(vararg command: String): Int {
        val process = ProcessBuilder(*command).redirectErrorStream(true).start()
        process.inputStream.readBytes()   // 出力がたまって止まらないように読み捨てる
        return process.waitFor()
    }

    @Synchronized
    override fun disconnect() {
        device?.close()
        device = null
        blockMotion(false)
    }

    override fun destroy() {
        disconnect()
        exitProcess(0)
    }

    private class Device {
        private val fd: FileDescriptor = Os.open("/dev/uhid", OsConstants.O_RDWR or OsConstants.O_CLOEXEC, 0)
        @Volatile var alive = true
            private set
        private val reader: Thread

        init {
            try {
                send(createRequest())
            } catch (e: ErrnoException) {
                Os.close(fd)
                throw e
            }
            reader = thread(name = "uhid", block = ::read)
        }

        fun close() {
            alive = false
            try { send(event(UHID_DESTROY, 4)) } catch (_: ErrnoException) { }
            reader.join()   // 読み取りが終わってから閉じる
            Os.close(fd)
        }

        /** カーネルからの通知を読み捨てる。問い合わせにだけは、待たせないよう「対応していない」と返す */
        private fun read() {
            val buffer = ByteArray(EVENT_SIZE)
            val poll = StructPollfd().also { it.fd = fd; it.events = OsConstants.POLLIN.toShort() }
            try {
                while (alive) {
                    if (Os.poll(arrayOf(poll), 200) == 0) continue
                    if (Os.read(fd, buffer, 0, buffer.size) < 8) continue
                    val request = ByteBuffer.wrap(buffer).order(ByteOrder.nativeOrder())
                    val reply = when (request.getInt(0)) {
                        UHID_GET_REPORT -> event(UHID_GET_REPORT_REPLY, 12)
                        UHID_SET_REPORT -> event(UHID_SET_REPORT_REPLY, 10)
                        else -> continue
                    }
                    send(reply.putInt(4, request.getInt(4)).putShort(8, OsConstants.EIO.toShort()))
                }
            } catch (_: ErrnoException) {
                alive = false
            }
        }

        private fun send(event: ByteBuffer) {
            Os.write(fd, event.array(), 0, event.capacity())
        }

        /** struct uhid_create2_req（linux/uhid.h）。隙間のない並び */
        private fun createRequest() = event(UHID_CREATE2, 4 + 128 + 64 + 64 + 2 + 2 + 4 * 4 + DESCRIPTOR.size).apply {
            position(4)
            put("KeyBar Cover Keyboard".toByteArray())
            position(4 + 128 + 64 + 64)
            putShort(DESCRIPTOR.size.toShort())
            putShort(BUS_USB)
            putInt(VENDOR)
            putInt(PRODUCT)
            putInt(0)   // version
            putInt(0)   // country
            put(DESCRIPTOR)
        }

        private fun event(type: Int, size: Int): ByteBuffer = ByteBuffer.allocate(size).order(ByteOrder.nativeOrder()).putInt(0, type)
    }

    private companion object {
        const val SAMSUNG_KEYBOARD = "com.samsung.android.honeyboard"

        const val UHID_DESTROY = 1
        const val UHID_GET_REPORT = 9
        const val UHID_GET_REPORT_REPLY = 10
        const val UHID_CREATE2 = 11
        const val UHID_SET_REPORT = 13
        const val UHID_SET_REPORT_REPLY = 14
        const val EVENT_SIZE = 4380
        const val BUS_USB: Short = 3
        const val VENDOR = 0x1234
        const val PRODUCT = 0x4342

        /** 標準的な USB キーボード（修飾キー 8 個と、同時押し 6 個まで） */
        val DESCRIPTOR = intArrayOf(
            0x05, 0x01, 0x09, 0x06, 0xA1, 0x01, 0x05, 0x07, 0x19, 0xE0, 0x29, 0xE7, 0x15, 0x00, 0x25, 0x01,
            0x75, 0x01, 0x95, 0x08, 0x81, 0x02, 0x95, 0x01, 0x75, 0x08, 0x81, 0x01, 0x95, 0x06, 0x75, 0x08,
            0x15, 0x00, 0x25, 0x65, 0x19, 0x00, 0x29, 0x65, 0x81, 0x00, 0xC0,
        ).map(Int::toByte).toByteArray()
    }
}
