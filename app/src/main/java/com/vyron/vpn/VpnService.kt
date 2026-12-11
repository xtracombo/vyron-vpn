
package com.vyron.vpn

class VpnService : android.net.VpnService() {

    override fun onStartCommand(
        intent: android.content.Intent?,
        flags: Int,
        startId: Int
    ): Int {
        return START_NOT_STICKY
    }
}
