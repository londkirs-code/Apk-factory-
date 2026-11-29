package com.londkirs.barcodia.legacy

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiConfiguration
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import com.google.zxing.client.result.WifiParsedResult

@Suppress("DEPRECATION")
object LegacyWifi {
    fun open(a:Activity, network:WifiParsedResult) {
        val wifi=a.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        if(Build.VERSION.SDK_INT<=22 && wifi!=null && runCatching { connect(wifi,network) }.getOrDefault(false)) {
            Toast.makeText(a,"נשלחה בקשת התחברות לרשת "+network.ssid,Toast.LENGTH_LONG).show()
        } else runCatching { a.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
            .onFailure { Toast.makeText(a,"הגדרות הרשת אינן זמינות",Toast.LENGTH_LONG).show() }
    }
    private fun quoted(input:String)="\""+input.replace("\\","\\\\").replace("\"","\\\"")+"\""
    private fun connect(wifi:WifiManager,n:WifiParsedResult):Boolean {
        if(!wifi.isWifiEnabled) return false
        val c=WifiConfiguration()
        c.SSID=quoted(n.ssid); c.hiddenSSID=n.isHidden
        val pass=n.password.orEmpty()
        when(n.networkEncryption?.uppercase(java.util.Locale.US)) {
            "WPA","WPA2" -> { c.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.WPA_PSK); c.preSharedKey=if(pass.matches(Regex("[a-fA-F0-9]{64}"))) pass else quoted(pass) }
            "WEP" -> { c.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.NONE); c.wepKeys[0]=if(pass.length in listOf(10,26,58) && pass.matches(Regex("[a-fA-F0-9]+"))) pass else quoted(pass); c.wepTxKeyIndex=0 }
            null,"","NOPASS" -> c.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.NONE)
            else -> return false
        }
        val id=wifi.addNetwork(c)
        return id>=0 && wifi.enableNetwork(id,true) && wifi.reconnect()
    }
}
