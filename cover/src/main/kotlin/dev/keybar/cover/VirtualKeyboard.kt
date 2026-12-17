package dev.keybar.cover

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.RemoteException
import rikka.shizuku.Shizuku
import java.util.concurrent.Executors

/**
 * Shizuku を通して仮想キーボードをつなぐ・外す。
 *
 * つなぎたいかどうか（wanted）だけを受け取り、Shizuku の起動・許可・切断のたびに実際の状態を合わせ直す。
 * アプリのプロセスが終わると、Shizuku 側のプロセスも終わって自動的に外れる。状態はすべてメインスレッドで扱う。
 */
object VirtualKeyboard {
    enum class Access { STOPPED, NOT_ALLOWED, READY }

    private val handler = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private val listeners = mutableSetOf<() -> Unit>()
    private var args: Shizuku.UserServiceArgs? = null
    private var service: IHidService? = null
    private var binding = false

    var wanted = false
        set(value) {
            if (field == value) return
            field = value
            sync()
        }
    @Volatile var connected = false
        private set
    /** つないだ後、標準キーボードが引っ込むなどの動きが収まったか */
    var settled = false
        private set
    /** 端末の「画面キーボードを表示」をオフにできたか */
    var screenKeyboardHidden = true
        private set
    var error: String? = null
        private set

    val shizuku: Access
        get() = when {
            !Shizuku.pingBinder() -> Access.STOPPED
            Shizuku.isPreV11() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED -> Access.NOT_ALLOWED
            else -> Access.READY
        }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            handler.removeCallbacks(timeout)
            binding = false
            service = IHidService.Stub.asInterface(binder)
            sync()
        }

        override fun onServiceDisconnected(name: ComponentName) = lost()
    }

    private val timeout = Runnable {
        binding = false
        error = "Shizuku did not respond"
        changed()
        retryLater()
    }
    private val settle = Runnable {
        settled = connected
        changed()
    }
    private val retry = Runnable { if (wanted && !connected) sync() }

    fun init(context: Context) {
        if (args != null) return
        args = Shizuku.UserServiceArgs(ComponentName(context.packageName, HidService::class.java.name))
            .processNameSuffix("hid")
            .daemon(false)
            .version(context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode.toInt())
        Shizuku.addBinderReceivedListenerSticky { handler.post(::sync) }
        Shizuku.addBinderDeadListener { handler.post(::lost) }
        Shizuku.addRequestPermissionResultListener { _, _ -> handler.post(::sync) }
    }

    fun addListener(listener: () -> Unit) { listeners += listener }

    fun removeListener(listener: () -> Unit) { listeners -= listener }

    /** 今の状態を wanted に合わせる。何度呼んでもよい */
    fun sync() {
        val service = service
        when {
            shizuku != Access.READY -> {
                connected = false
                settled = false
            }
            service != null -> apply(service, wanted)
            wanted && !binding -> bind()
        }
        changed()
    }

    private fun bind() {
        error = null
        binding = true
        handler.postDelayed(timeout, TIMEOUT_MS)
        try {
            Shizuku.bindUserService(args!!, connection)
        } catch (e: RuntimeException) {
            handler.removeCallbacks(timeout)
            binding = false
            error = e.message ?: e.javaClass.simpleName
            retryLater()
        }
    }

    /** アプリの更新直後などに失敗しても、つなぎたい間は間隔を空けてやり直す */
    private fun retryLater() {
        handler.removeCallbacks(retry)
        handler.postDelayed(retry, FAILED_RETRY_MS)
    }

    private fun apply(service: IHidService, connect: Boolean) = worker.execute {
        var isNew = false
        val failure = attempt { if (connect) isNew = service.connect() else service.disconnect() }
        handler.post {
            if (service !== this.service) return@post   // 途中でサービスが入れ替わった
            connected = connect && failure == null
            handler.removeCallbacks(settle)
            settled = connected && !isNew
            error = failure?.let { it.message ?: it.javaClass.simpleName }
            if (failure != null) retryLater()
            changed()
        }
        if (isNew) {
            Thread.sleep(SETTLE_MS)   // 端末がキーボードを認識してから切り替える
            resetSetting(service)
        }
    }

    private fun resetSetting(service: IHidService) {
        val failure = attempt { service.hideScreenKeyboard() }
        handler.post {
            screenKeyboardHidden = failure == null
            changed()
            handler.postDelayed(settle, HIDE_MS)
        }
    }

    private fun attempt(action: () -> Unit): Exception? = try {
        action()
        null
    } catch (e: RemoteException) {
        e
    } catch (e: RuntimeException) {
        e
    }

    private fun lost() {
        handler.removeCallbacks(timeout)
        handler.removeCallbacks(settle)
        service = null
        binding = false
        connected = false
        settled = false
        changed()
        // Shizuku が動いたままサービスだけ落ちたときは、少し待ってからつなぎ直す
        handler.postDelayed(::sync, RETRY_MS)
    }

    private fun changed() = listeners.toList().forEach { it() }

    private const val TIMEOUT_MS = 15_000L
    private const val RETRY_MS = 2_000L
    private const val SETTLE_MS = 1_000L
    private const val HIDE_MS = 500L
    private const val FAILED_RETRY_MS = 10_000L
}
