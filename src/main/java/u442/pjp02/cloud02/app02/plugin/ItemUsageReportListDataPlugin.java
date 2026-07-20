package u442.pjp02.cloud02.app02.plugin;

import kd.bos.algo.Algo;
import kd.bos.algo.AlgoEnv;
import kd.bos.algo.DataSet;
import kd.bos.algo.DataType;
import kd.bos.algo.Field;
import kd.bos.algo.RowMeta;
import kd.bos.dataentity.entity.DynamicObject;
import kd.bos.dataentity.entity.DynamicObjectCollection;
import kd.bos.entity.report.AbstractReportColumn;
import kd.bos.entity.report.AbstractReportListDataPlugin;
import kd.bos.entity.report.ReportColumn;
import kd.bos.entity.report.ReportQueryParam;
import kd.bos.orm.query.QCP;
import kd.bos.orm.query.QFilter;
import kd.bos.servicehelper.BusinessDataServiceHelper;
import kd.bos.servicehelper.QueryServiceHelper;
import kd.bos.servicehelper.user.UserServiceHelper;
import kd.sdk.plugin.Plugin;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

public class ItemUsageReportListDataPlugin extends AbstractReportListDataPlugin implements Plugin {

    private static final String FORM_ID = "u442_helper";
    private static final String ENTRY_ENTITY = "u442_helperentry";

    @Override
    public DataSet query(ReportQueryParam param, Object obj) throws Throwable {
        long userId = UserServiceHelper.getCurrentUserId();
        int year = LocalDate.now().getYear();

        DynamicObjectCollection bills = QueryServiceHelper.query(FORM_ID,
                "id,createtime",
                new QFilter[]{
                        new QFilter("auditor", QCP.equals, userId),
                        new QFilter("billstatus", QCP.equals, "C")
                });

        Map<String, Map<Integer, BigDecimal>> dataMap = new LinkedHashMap<>();
        Set<Integer> activeMonths = new TreeSet<>();

        if (bills != null) {
            for (DynamicObject bill : bills) {
                Object pk = bill.getPkValue();
                if (pk == null) continue;

                DynamicObject fullBill = BusinessDataServiceHelper.loadSingle(pk, FORM_ID);
                if (fullBill == null) continue;

                Date auditTime = fullBill.getDate("createtime");
                if (auditTime == null) continue;
                Calendar cal = Calendar.getInstance();
                cal.setTime(auditTime);
                int billYear = cal.get(Calendar.YEAR);
                int month = cal.get(Calendar.MONTH) + 1;
                if (billYear != year) continue;

                DynamicObjectCollection entries = fullBill.getDynamicObjectCollection(ENTRY_ENTITY);
                if (entries == null) continue;

                for (DynamicObject entry : entries) {
                    DynamicObject item = entry.getDynamicObject("u442_helpthing");
                    if (item == null) continue;
                    String itemName = item.getString("name");
                    if (itemName == null || itemName.isEmpty()) continue;

                    Object qtyVal = entry.get("u442_helpqty");
                    BigDecimal qty = qtyVal instanceof BigDecimal ? (BigDecimal) qtyVal : BigDecimal.ZERO;

                    dataMap.computeIfAbsent(itemName, k -> new HashMap<>());
                    dataMap.get(itemName).merge(month, qty, BigDecimal::add);
                    activeMonths.add(month);
                }
            }
        }

        List<Object[]> rows = new ArrayList<>();
        int seq = 1;
        for (Map.Entry<String, Map<Integer, BigDecimal>> entry : dataMap.entrySet()) {
            Object[] row = new Object[2 + activeMonths.size()];
            row[0] = seq++;
            row[1] = entry.getKey();
            int ci = 2;
            for (int m : activeMonths) {
                row[ci++] = entry.getValue().getOrDefault(m, BigDecimal.ZERO);
            }
            rows.add(row);
        }

        Object[] totalRow = new Object[2 + activeMonths.size()];
        totalRow[0] = null;
        totalRow[1] = "合计";
        int ci = 2;
        for (int m : activeMonths) {
            BigDecimal sum = BigDecimal.ZERO;
            for (Object[] row : rows) {
                sum = sum.add((BigDecimal) row[ci]);
            }
            totalRow[ci++] = sum;
        }
        rows.add(totalRow);

        if (rows.isEmpty()) {
            rows.add(new Object[]{null, "（无数据）"});
        }

        List<Field> fields = new ArrayList<>();
        fields.add(new Field("seq", DataType.IntegerType));
        fields.add(new Field("itemName", DataType.StringType));
        for (int m : activeMonths) {
            fields.add(new Field("month_" + m, DataType.BigDecimalType));
        }
        RowMeta rowMeta = new RowMeta(fields.toArray(new Field[0]));

        Algo algo = Algo.create(AlgoEnv.JVM.getName());
        return algo.createDataSet(rows, rowMeta);
    }

    @Override
    public List<AbstractReportColumn> getColumns(List<AbstractReportColumn> columns) throws Throwable {
        List<AbstractReportColumn> result = new ArrayList<>();

        ReportColumn seqCol = new ReportColumn();
        seqCol.setFieldKey("seq");
        seqCol.setCaption(new kd.bos.dataentity.entity.LocaleString("序列", ""));
        seqCol.setFieldType(ReportColumn.TYPE_INTEGER);
        result.add(seqCol);

        ReportColumn nameCol = new ReportColumn();
        nameCol.setFieldKey("itemName");
        nameCol.setCaption(new kd.bos.dataentity.entity.LocaleString("物品", ""));
        nameCol.setFieldType(ReportColumn.TYPE_TEXT);
        result.add(nameCol);

        return result;
    }

    @Override
    public void getDynamicColumns(kd.bos.entity.report.DynamicReportColumnEvent event) {
    }
}
