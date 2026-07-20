package u442.pjp02.cloud02.app02.plugin;

import kd.bos.dataentity.entity.LocaleString;
import kd.bos.dataentity.entity.DynamicObject;
import kd.bos.dataentity.entity.DynamicObjectCollection;
import kd.bos.entity.report.AbstractReportColumn;
import kd.bos.entity.report.ReportColumn;
import kd.bos.orm.query.QCP;
import kd.bos.orm.query.QFilter;
import kd.bos.report.events.CellStyleRule;
import kd.bos.report.events.CreateColumnEvent;
import kd.bos.report.plugin.AbstractReportFormPlugin;
import kd.bos.servicehelper.QueryServiceHelper;
import kd.bos.servicehelper.user.UserServiceHelper;
import kd.sdk.plugin.Plugin;

import java.time.LocalDate;
import java.util.*;

public class ItemUsageReportFormPlugin extends AbstractReportFormPlugin implements Plugin {

    private static final String FORM_ID = "u442_helper";

    @Override
    public void afterCreateColumn(CreateColumnEvent event) {
        List<Integer> months = getActiveMonths();
        String[] names = {"一月", "二月", "三月", "四月", "五月", "六月",
                "七月", "八月", "九月", "十月", "十一月", "十二月"};

        List<AbstractReportColumn> cols = event.getColumns();
        // 保留前两列(序号,物品)，在后面插入月份列
        List<AbstractReportColumn> base = new ArrayList<>(cols.subList(0, Math.min(2, cols.size())));
        for (int m : months) {
            ReportColumn col = new ReportColumn();
            col.setFieldKey("month_" + m);
            col.setCaption(new LocaleString(names[m - 1], ""));
            col.setFieldType(ReportColumn.TYPE_DECIMAL);
            col.setScale(0);
            base.add(col);
        }
        cols.clear();
        cols.addAll(base);
    }

    @Override
    public void setCellStyleRules(List<CellStyleRule> rules) {
        List<Integer> months = getActiveMonths();
        for (int m : months) {
            CellStyleRule r = new CellStyleRule();
            r.setFieldKey("month_" + m);
            r.setCondition("[itemName] = '合计'");
            r.setBackgroundColor("FFFF00");
            r.setForeColor("FF0000");
            rules.add(r);
        }
        CellStyleRule label = new CellStyleRule();
        label.setFieldKey("itemName");
        label.setCondition("[itemName] = '合计'");
        label.setBackgroundColor("FFFF00");
        rules.add(label);
    }

    private List<Integer> getActiveMonths() {
        long userId = UserServiceHelper.getCurrentUserId();
        int year = LocalDate.now().getYear();
        DynamicObjectCollection bills = QueryServiceHelper.query(FORM_ID,
                "createtime",
                new QFilter[]{
                        new QFilter("auditor", QCP.equals, userId),
                        new QFilter("billstatus", QCP.equals, "C")
                });
        Set<Integer> months = new TreeSet<>();
        if (bills != null) {
            for (DynamicObject bill : bills) {
                Date d = bill.getDate("createtime");
                if (d == null) continue;
                Calendar cal = Calendar.getInstance();
                cal.setTime(d);
                if (cal.get(Calendar.YEAR) != year) continue;
                months.add(cal.get(Calendar.MONTH) + 1);
            }
        }
        return new ArrayList<>(months);
    }
}
