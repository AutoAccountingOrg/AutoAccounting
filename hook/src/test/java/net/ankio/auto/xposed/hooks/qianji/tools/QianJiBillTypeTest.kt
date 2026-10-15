package net.ankio.auto.xposed.hooks.qianji.tools

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.google.gson.Gson
import kotlinx.coroutines.runBlocking
import net.ankio.auto.xposed.core.utils.AppRuntime
import net.ankio.auto.xposed.core.utils.DataUtils
import net.ankio.auto.xposed.hooks.qianji.QianjiHooker
import org.ezbook.server.constant.AssetsType
import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.AssetsModel
import org.ezbook.server.db.model.BillInfoModel
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 钱迹账单类型 <-> 自动记账账单类型 映射 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class QianJiBillTypeTest {
    @Before fun setUp() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        AppRuntime.init(app, javaClass.classLoader!!, QianjiHooker())
    }

    private fun bill(type: BillType, to: String = "") = BillInfoModel().apply { this.type = type; accountNameTo = to }

    /** 非转账类型双向映射可往返 */
    @Test fun nonTransferTypesRoundTrip() = runBlocking {
        BillType.entries.filter { it != BillType.Transfer }.forEach { t ->
            assertEquals(t.name, t, QianJiBillType.toAuto(QianJiBillType.toQianJi(bill(t))))
        }
    }

    @Test fun creditTransferAndUnknownMapToAuto() {
        assertEquals(BillType.Transfer, QianJiBillType.toAuto(QianJiBillType.TransferCredit.value))
        assertEquals(BillType.Expend, QianJiBillType.toAuto(999))
    }

    /** 转账：目标账户为信用卡时记为“信用卡还款”，否则普通转账（账户来自 sync_assets） */
    @Test fun transferToCreditCardBecomesCreditRepayment() = runBlocking {
        val assets = arrayOf(
            AssetsModel().apply { name = "招商信用卡"; type = AssetsType.CREDIT },
            AssetsModel().apply { name = "工商银行"; type = AssetsType.NORMAL },
        )
        DataUtils.set("sync_assets", Gson().toJson(assets))
        assertEquals(QianJiBillType.TransferCredit.value, QianJiBillType.toQianJi(bill(BillType.Transfer, "招商信用卡")))
        assertEquals(QianJiBillType.Transfer.value, QianJiBillType.toQianJi(bill(BillType.Transfer, "工商银行")))
        assertEquals(QianJiBillType.Transfer.value, QianJiBillType.toQianJi(bill(BillType.Transfer, "不存在")))
    }
}
