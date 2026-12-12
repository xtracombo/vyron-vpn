package com.vyron.vpn

import android.content.Context
import go.Seq
import libv2ray.CoreCallbackHandler
import libv2ray.CoreController
import libv2ray.Libv2ray

class XrayEngine(context: Context) : CoreCallbackHandler {

    private val appContext = context.applicationContext
    private var controller: CoreController? = null
    private var running = false

    companion object {
        private var initialized = false
    }

    init {
        synchronized(XrayEngine::class.java) {
            if (!initialized) {
                Seq.setContext(appContext)
                Libv2ray.touch()

                Libv2ray.initCoreEnv(
                    appContext.filesDir.absolutePath,
                    appContext.applicationInfo.nativeLibraryDir
                )

                initialized = true
            }
        }

        controller = Libv2ray.newCoreController(this)
    }

    @Synchronized
    fun start(configJson: String): Boolean {
        if (running) return true

        return try {
            val core = controller
                ?: throw IllegalStateException("Xray Core belum siap")

            core.startLoop(configJson)
            running = true
            true
        } catch (e: Exception) {
            running = false
            throw IllegalStateException(
                "Gagal menjalankan Xray: ${e.message}",
                e
            )
        }
    }

    @Synchronized
    fun stop(): Boolean {
        if (!running) return true

        return try {
            controller?.stopLoop()
            running = false
            true
        } catch (e: Exception) {
            throw IllegalStateException(
                "Gagal menghentikan Xray: ${e.message}",
                e
            )
        }
    }

    fun isRunning(): Boolean {
        return running
    }

    override fun startup(): Long {
        return 0
    }

    override fun shutdown(): Long {
        running = false
        return 0
    }

    override fun onEmitStatus(
        status: Long,
        message: String
    ): Long {
        return 0
    }
}
