package net.ankio.auto.export

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import net.ankio.auto.service.CoreService

class BillExportAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            BillExportScheduler.configure(context)
            CoreService.startFromBackground(context, intent.action ?: "boot")
            return
        }
        if (intent.action == BillExportScheduler.ACTION_ALARM) {
            BillExportScheduler.handleAlarm(
                context,
                intent.getIntExtra(BillExportWorker.KEY_DAY_OFFSET, 0),
            )
        }
    }
}
