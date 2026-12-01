package com.grexid.securityexplorer.features.testing

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.grexid.securityexplorer.MainActivity
import com.grexid.securityexplorer.features.settings.model.TestScenario

internal class TestNotifications(private val context: Context) {
    fun hasPermission(): Boolean = (Build.VERSION.SDK_INT < 33 ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
        context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    fun post(language: String, scenario: TestScenario, seed: Int): Boolean {
        if (!hasPermission()) return false
        val manager = context.getSystemService(NotificationManager::class.java)
        val english = language == "en"
        val scenarioName = when (scenario) {
            TestScenario.CRITICAL -> if (english) "Critical alert" else "Alerta crítica"
            TestScenario.CONNECTION_FAILURE -> if (english) "Simulated offline connection" else "Sin conexión simulada"
            TestScenario.PERMISSION_DENIED -> if (english) "Simulated permission denied" else "Permiso denegado simulado"
            TestScenario.RATE_LIMIT -> if (english) "Simulated request limit" else "Límite de peticiones simulado"
            TestScenario.EMPTY -> if (english) "Empty test data" else "Datos de prueba vacíos"
            TestScenario.RANDOM -> if (english) "Random test event" else "Evento aleatorio de prueba"
            else -> if (english) "Test notification" else "Notificación de prueba"
        }
        val channel = NotificationChannel("grexid_test", if (english) "GrexID test notifications" else "Notificaciones de prueba GrexID", NotificationManager.IMPORTANCE_HIGH)
        manager.createNotificationChannel(channel)
        if (manager.getNotificationChannel("grexid_test")?.importance == NotificationManager.IMPORTANCE_NONE) return false
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = Notification.Builder(context, "grexid_test")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("TEST · $scenarioName")
            .setContentText(if (english) "Synthetic scenario: $scenarioName · seed $seed. Not a real alert." else "Escenario sintético: $scenarioName · semilla $seed. No es una alerta real.")
            .setStyle(Notification.BigTextStyle().bigText(if (english) "$scenarioName · seed $seed. This is an offline test notification. GrexID was not contacted." else "$scenarioName · semilla $seed. Esta notificación es una prueba offline. No se ha consultado GrexID."))
            .setContentIntent(open).setAutoCancel(true).build()
        manager.notify(9001, notification)
        return true
    }
}


