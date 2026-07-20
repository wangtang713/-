package u442.pjp02.cloud02.app02.plugin;

import kd.bos.dataentity.entity.DynamicObject;
import kd.bos.dataentity.entity.DynamicObjectCollection;
import kd.bos.entity.datamodel.ListSelectedRow;
import kd.bos.entity.datamodel.ListSelectedRowCollection;
import kd.bos.form.control.events.ItemClickEvent;
import kd.bos.list.plugin.AbstractListPlugin;
import kd.bos.orm.query.QCP;
import kd.bos.orm.query.QFilter;
import kd.bos.servicehelper.BusinessDataServiceHelper;
import kd.sdk.plugin.Plugin;

import java.util.EventObject;

public class RegistrationListPlugin extends AbstractListPlugin implements Plugin {

    private static final String REG_FORM_ID = "u442_registration";
    private static final String REG_ENTRY = "u442_registrationentry";
    private static final String INV_FORM_ID = "u442_inventory";
    private static final String INV_ENTRY = "u442_inventoryentry";

    @Override
    public void registerListener(EventObject e) {
        super.registerListener(e);
        addItemClickListeners("u442_inmap");
    }

    @Override
    public void itemClick(ItemClickEvent evt) {
        try {
            if ("u442_inmap".equals(evt.getItemKey())) {
                handleInStock();
            }
        } catch (Exception e) {
            this.getView().showMessage("执行出错：" + e.getMessage());
        }
    }

    private void handleInStock() {
        ListSelectedRowCollection rows = getSelectedRows();
        if (rows == null || rows.size() == 0) {
            this.getView().showMessage("请先选择办公用品登记单");
            return;
        }

        try {
            for (Object row : rows) {
                Object pk = ((ListSelectedRow) row).getPrimaryKeyValue();
                if (pk == null) continue;

                DynamicObject bill = BusinessDataServiceHelper.loadSingle(pk, REG_FORM_ID,
                        "billno,billstatus,"
                        + REG_ENTRY + ".u442_writthing,"
                        + REG_ENTRY + ".u442_writqty,"
                        + REG_ENTRY + ".u442_builtattachment,"
                        + REG_ENTRY + ".u442_writtbill");

                if (bill == null) {
                    this.getView().showMessage("单据不存在");
                    continue;
                }

                String billStatus = bill.getString("billstatus");
                if (!"C".equals(billStatus)) {
                    this.getView().showMessage("单据【" + bill.getString("billno") + "】不是已审核状态（当前状态码：" + billStatus + "），不能入库");
                    continue;
                }

                DynamicObjectCollection entries = bill.getDynamicObjectCollection(REG_ENTRY);
                if (entries == null || entries.size() == 0) {
                    this.getView().showMessage("单据【" + bill.getString("billno") + "】没有明细行");
                    continue;
                }

                String billNo = bill.getString("billno");
                boolean allSuccess = true;

                for (DynamicObject entry : entries) {
                    DynamicObject item = entry.getDynamicObject("u442_writthing");
                    if (item == null) continue;

                    Object itemPk = item.getPkValue();
                    Object regQty = entry.get("u442_writqty");
                    if (regQty == null) continue;

                    DynamicObject inv = BusinessDataServiceHelper.loadSingle(
                            INV_FORM_ID, "id,u442_bulidqty",
                            new QFilter[]{new QFilter("u442_bulidthing", QCP.equals, itemPk)});

                    if (inv != null) {
                        Number oldQty = (Number) inv.get("u442_bulidqty");
                        double newQty = oldQty.doubleValue() + ((Number) regQty).doubleValue();
                        inv.set("u442_bulidqty", newQty);
                        BusinessDataServiceHelper.save(inv.getDataEntityType(), new DynamicObject[]{inv});
                    } else {
                        this.getView().showMessage("系统中暂无 " + item.getString("name") + " 的库存单，请先在单据界面为该物品入库创建首条记录");
                        allSuccess = false;
                    }
                }

                if (!allSuccess) {
                    this.getView().showMessage("部分明细入库失败，请检查后重试");
                    continue;
                }

                bill.set("billstatus", "已入库");
                DynamicObjectCollection regEntries = bill.getDynamicObjectCollection(REG_ENTRY);
                if (regEntries != null) {
                    for (DynamicObject regEntry : regEntries) {
                        regEntry.set("u442_writtbill", "已入库");
                    }
                }
                BusinessDataServiceHelper.save(bill.getDataEntityType(), new DynamicObject[]{bill});
            }

            this.getView().showMessage("入库成功");
            reload();
        } catch (Exception ex) {
            this.getView().showMessage("入库失败：" + ex.getMessage());
        }
    }
}
