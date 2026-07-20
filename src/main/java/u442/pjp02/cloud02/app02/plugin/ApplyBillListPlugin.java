package u442.pjp02.cloud02.app02.plugin;

import kd.bos.dataentity.entity.DynamicObject;
import kd.bos.dataentity.entity.DynamicObjectCollection;
import kd.bos.entity.datamodel.ListSelectedRowCollection;
import kd.bos.form.control.events.ItemClickEvent;
import kd.bos.list.plugin.AbstractListPlugin;
import kd.bos.orm.query.QCP;
import kd.bos.orm.query.QFilter;
import kd.bos.servicehelper.BusinessDataServiceHelper;
import kd.bos.servicehelper.QueryServiceHelper;
import kd.sdk.plugin.Plugin;

import java.util.EventObject;

/**
 * 领用单列表插件 - 工具栏关闭/废弃按钮
 */
public class ApplyBillListPlugin extends AbstractListPlugin implements Plugin {

    private static final String LIST_FORM_ID = "u442_helper";
    private static final String ENTRY_ENTITY = "u442_helperentry";

    @Override
    public void registerListener(EventObject e) {
        super.registerListener(e);
        addItemClickListeners("u442_close", "u442_discard");
    }

    @Override
    public void itemClick(ItemClickEvent evt) {
        String key = evt.getItemKey();
        if ("u442_close".equals(key)) {
            handleClose();
        } else if ("u442_discard".equals(key)) {
            handleDiscard();
        } else {
            super.itemClick(evt);
        }
    }

    private void handleClose() {
        if (!checkSelectedAndStatus("已审核", "仅已审核的单据可关闭")) return;
        ListSelectedRowCollection rows = getSelectedRows();
        try {
            for (Object row : rows) {
                Object pk = getIdFromRow(row);
                if (pk == null) continue;
                DynamicObject bill = BusinessDataServiceHelper.loadSingle(pk, LIST_FORM_ID, "billstatus");
                bill.set("billstatus", "已关闭");
                BusinessDataServiceHelper.save(bill.getDataEntityType(), new DynamicObject[]{bill});
            }
            this.getView().showMessage("关闭成功");
            reload();
        } catch (Exception ex) {
            this.getView().showMessage("关闭失败：" + ex.getMessage());
        }
    }

    private void handleDiscard() {
        if (!checkSelectedAndStatus("已审核", "仅已审核的单据可废弃")) return;
        ListSelectedRowCollection rows = getSelectedRows();
        try {
            for (Object row : rows) {
                Object pk = getIdFromRow(row);
                if (pk == null) continue;
                DynamicObject bill = BusinessDataServiceHelper.loadSingle(pk, LIST_FORM_ID);
                DynamicObjectCollection entries = bill.getDynamicObjectCollection(ENTRY_ENTITY);
                if (entries != null) {
                    for (DynamicObject entry : entries) {
                        DynamicObject item = entry.getDynamicObject("u442_helpthing");
                        Object qty = entry.get("u442_helpqty");
                        if (item != null && qty instanceof Number) {
                            Object itemPk = item.getPkValue();
                            if (itemPk != null) {
                                addStockBack(itemPk, ((Number) qty).intValue());
                            }
                        }
                    }
                }
                bill.set("billstatus", "已废弃");
                BusinessDataServiceHelper.save(bill.getDataEntityType(), new DynamicObject[]{bill});
            }
            this.getView().showMessage("废弃成功，库存已返还");
            reload();
        } catch (Exception ex) {
            this.getView().showMessage("废弃失败：" + ex.getMessage());
        }
    }

    private boolean checkSelectedAndStatus(String requiredStatus, String msg) {
        ListSelectedRowCollection rows = getSelectedRows();
        if (rows == null || rows.size() == 0) {
            this.getView().showMessage("请先选择领用单");
            return false;
        }
        Object status = this.getModel().getValue("billstatus");
        if (!requiredStatus.equals(status)) {
            this.getView().showMessage(msg);
            return false;
        }
        return true;
    }

    private Object getIdFromRow(Object row) {
        if (row instanceof DynamicObject) {
            return ((DynamicObject) row).getPkValue();
        }
        return null;
    }

    private void addStockBack(Object itemPk, int qty) {
        String invEntity = "u442_inventory";
        String invItemField = "u442_bulidthing";
        String invQtyField = "u442_bulidqty";
        DynamicObjectCollection invs = QueryServiceHelper.query(invEntity, "id," + invQtyField,
                new QFilter[]{new QFilter(invItemField, QCP.equals, itemPk)});
        if (invs != null && invs.size() > 0) {
            DynamicObject inv = invs.get(0);
            Number oldQty = (Number) inv.get(invQtyField);
            inv.set(invQtyField, oldQty.intValue() + qty);
            BusinessDataServiceHelper.save(inv.getDataEntityType(), new DynamicObject[]{inv});
        }
    }
}
