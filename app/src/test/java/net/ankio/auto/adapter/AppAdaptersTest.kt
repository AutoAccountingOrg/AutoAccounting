package net.ankio.auto.adapter

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import net.ankio.auto.utils.SystemUtils
import org.ezbook.server.constant.BillType
import org.ezbook.server.constant.DefaultData
import org.ezbook.server.db.model.BillInfoModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.Locale

/** 记账 App 适配器：同步账单时构造的 Intent / URI */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AppAdaptersTest {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).parse("2026-10-15 14:10:00")!!.time

    @Before fun setUp() {
        SystemUtils.init(app)
        val pm = shadowOf(app.packageManager)
        listOf("yimu", "yyjz", "xxjz").forEach { s ->
            val c = ComponentName("pkg.$s", "pkg.$s.Main")
            pm.addActivityIfNotPresent(c)
            pm.addIntentFilterForActivity(c, IntentFilter(Intent.ACTION_VIEW).apply { addDataScheme(s); addCategory(Intent.CATEGORY_DEFAULT) })
        }
    }

    private fun bill(t: BillType = BillType.Expend) = BillInfoModel().apply {
        type = t; money = 12.5; cateName = "餐饮-午餐"; remark = "豆浆 油条"; this.time = this@AppAdaptersTest.time
        accountNameFrom = "微信"; bookName = "家庭"; tags = "a,b,"
    }

    private fun sync(a: IAppAdapter, b: BillInfoModel): Uri? { a.syncBill(b); return shadowOf(app).nextStartedActivity?.data }

    @Test fun adapterListIsWellFormed() {
        val list = AppAdapterManager.adapterList()
        assertEquals(list.size, list.map { it.pkg }.toSet().size)
        list.forEach { assertTrue(it.javaClass.simpleName, it.pkg.isNotBlank() && it.name.isNotBlank() && it.desc.isNotBlank()) }
        assertTrue(list.first() is AutoAdapter)
    }

    @Test fun autoAdapterLaunchesNothing() = assertNull(sync(AutoAdapter(), bill()))

    @Test fun yiMuExpendUri() {
        val u = sync(YiMuAdapter(), bill())!!
        assertEquals("yimu", u.scheme); assertEquals("/addbill", u.path)
        assertEquals("12.5", u.getQueryParameter("money"))
        assertEquals("餐饮", u.getQueryParameter("parentCategory")); assertEquals("午餐", u.getQueryParameter("childCategory"))
        assertEquals("2026-10-15 14:10:00", u.getQueryParameter("time"))
        assertEquals("微信", u.getQueryParameter("asset")); assertEquals("家庭", u.getQueryParameter("bookName"))
        assertEquals("a,b", u.getQueryParameter("tags"))
    }

    /** 收入：一木的父类固定为“收入”，原一级分类作为子类 */
    @Test fun yiMuIncomeUsesIncomeParent() {
        val u = sync(YiMuAdapter(), bill(BillType.Income))!!
        assertEquals("收入", u.getQueryParameter("parentCategory")); assertEquals("餐饮", u.getQueryParameter("childCategory"))
    }

    @Test fun yiMuSkipsUnsupportedTypes() = assertNull(sync(YiMuAdapter(), bill(BillType.ExpendLending)))

    @Test fun yiYuExpendUri() {
        val u = sync(YiYuAdapter(), bill())!!
        assertEquals("yyjz", u.scheme)
        assertEquals("0", u.getQueryParameter("type")); assertEquals("12.5", u.getQueryParameter("money"))
        assertEquals("午餐", u.getQueryParameter("category")); assertEquals("家庭", u.getQueryParameter("book"))
        assertEquals("微信", u.getQueryParameter("asset1")); assertNull(u.getQueryParameter("asset2"))
        assertEquals("2026-10-15 14:10:00", u.getQueryParameter("datetime")); assertEquals("a,b", u.getQueryParameter("tags"))
    }

    @Test fun yiYuTransferCarriesBothAssetsAndAbsFee() {
        val b = bill(BillType.Transfer).apply { accountNameTo = "招商银行"; fee = -1.5 }
        val u = sync(YiYuAdapter(), b)!!
        assertEquals("2", u.getQueryParameter("type"))
        assertEquals("微信", u.getQueryParameter("asset1")); assertEquals("招商银行", u.getQueryParameter("asset2"))
        assertEquals("1.5", u.getQueryParameter("fee"))
        assertNull(u.getQueryParameter("category"))
    }

    @Test fun xiaoXinExpendUri() {
        val u = sync(XiaoXinAdapter(), bill())!!
        assertEquals("xxjz", u.scheme); assertEquals("/create", u.path)
        assertEquals("支出", u.getQueryParameter("type")); assertEquals("12.5", u.getQueryParameter("amount"))
        assertEquals("微信", u.getQueryParameter("account"))
        assertEquals("餐饮", u.getQueryParameter("parent")); assertEquals("午餐", u.getQueryParameter("child"))
        assertEquals("CNY", u.getQueryParameter("currency"))
    }

    /** 拉起目标 App 时补齐 NEW_TASK 与 NO_ANIMATION，并回调 onStarted */
    @Test fun launchAddsTaskFlagsAndCallsBack() {
        var started = false
        val ok = SystemUtils.startActivityIfResolvable(Intent(Intent.ACTION_VIEW, Uri.parse("yimu://api/addbill")), "一木") { started = true }
        val i = shadowOf(app).nextStartedActivity
        assertTrue(ok && started)
        assertTrue(i.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0 && i.flags and Intent.FLAG_ACTIVITY_NO_ANIMATION != 0)
    }

    // ===== 钱迹（纯逻辑：开关通过 QianJiSyncOptions 注入）=====
    private fun qj(b: BillInfoModel, o: QianJiSyncOptions = QianJiSyncOptions(), type: Int = 0) =
        Uri.parse(QianJiAdapter().buildSyncUri(b, type, o).toString())

    @Test fun qianJiMinimalUri() {
        val u = qj(bill())
        assertEquals("0", u.getQueryParameter("type")); assertEquals("12.5", u.getQueryParameter("money"))
        assertEquals("2026-10-15 14:10:00", u.getQueryParameter("time"))
        assertEquals("餐饮/::/午餐", u.getQueryParameter("catename")); assertEquals("0", u.getQueryParameter("catechoose"))
        assertEquals("豆浆 油条", u.getQueryParameter("remark")); assertEquals("CNY", u.getQueryParameter("currency"))
        assertEquals("0", u.getQueryParameter("showresult"))
        // 关闭的功能不应出现
        listOf("bookname", "accountname", "fee", "discount", "tag", "flag").forEach { assertNull(it, u.getQueryParameter(it)) }
    }

    @Test fun qianJiFeatureFlagsAddParams() {
        val b = bill().apply { accountNameTo = "招商银行"; currency = "USD"; id = 7 }
        val u = qj(b, QianJiSyncOptions(featureMultiBook = true, featureAssetManage = true, featureMultiCurrency = true,
            featureTag = true, billFlagNotCount = true, showSuccessPopup = true, bookCount = { 2 }))
        assertEquals("家庭", u.getQueryParameter("bookname"))
        assertEquals("微信", u.getQueryParameter("accountname")); assertEquals("招商银行", u.getQueryParameter("accountname2"))
        assertEquals("USD", u.getQueryParameter("currency")); assertEquals("a,b,", u.getQueryParameter("tag"))
        assertEquals("7", u.getQueryParameter("id")); assertTrue(u.getQueryParameter("flag") != null)
        assertNull(u.getQueryParameter("showresult"))
    }

    /** 单账本或默认账本时不传 bookname */
    @Test fun qianJiOmitsBookForSingleOrDefaultBook() {
        assertNull(qj(bill(), QianJiSyncOptions(featureMultiBook = true, bookCount = { 1 })).getQueryParameter("bookname"))
        val d = bill().apply { bookName = DefaultData.DEFAULT_BOOK_NAME }
        assertNull(qj(d, QianJiSyncOptions(featureMultiBook = true, bookCount = { 3 })).getQueryParameter("bookname"))
    }

    /** 负手续费 -> fee（并计入总额）；正值 -> 优惠 discount */
    @Test fun qianJiFeeAndDiscount() {
        val neg = qj(bill().apply { fee = -2.0 }, QianJiSyncOptions(featureFee = true))
        assertEquals("2.0", neg.getQueryParameter("fee")); assertEquals("14.5", neg.getQueryParameter("money"))
        val pos = qj(bill().apply { fee = 1.0 }, QianJiSyncOptions(featureFee = true))
        assertEquals("1.0", pos.getQueryParameter("discount")); assertEquals("12.5", pos.getQueryParameter("money"))
    }

    @Test fun qianJiTypeMapping() {
        val a = QianJiAdapter()
        fun t(bt: BillType, x: Boolean, credit: Boolean = false) = a.toQianJiType(bill(bt), x) { credit }
        assertEquals(2, t(BillType.Transfer, false)); assertEquals(3, t(BillType.Transfer, false, credit = true))
        assertEquals(5, t(BillType.ExpendReimbursement, false))
        assertEquals(15, t(BillType.ExpendLending, true)); assertEquals(0, t(BillType.ExpendLending, false))
        assertEquals(20, t(BillType.IncomeRefund, true)); assertEquals(1, t(BillType.IncomeRefund, false))
    }
}
