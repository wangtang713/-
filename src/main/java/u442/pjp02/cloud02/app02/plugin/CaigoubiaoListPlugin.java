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

public class CaigoubiaoListPlugin extends AbstractListPlugin implements Plugin {
    @Override
    public void registerListener(EventObject e) {
        super.registerListener(e);
        addItemClickListeners("u442_load", "u442_query");
    }

    @Override
    public void itemClick(ItemClickEvent evt) {
        String itemKey = evt.getItemKey();
        ListSelectedRowCollection rows = getSelectedRows();
        if (rows == null || rows.size() == 0) {
            this.getView().showMessage("请先选择行");
            return;
        }

        if ("u442_load".equals(itemKey)) {
            for (Object row : rows) {
                Object pk = ((DynamicObject) row).getPkValue();
                if (pk == null) continue;

                // BusinessDataServiceHelper 方式
                DynamicObject bill = BusinessDataServiceHelper.loadSingle(pk, "u442_caigoubiao");
                DynamicObjectCollection entryentity = bill.getDynamicObjectCollection("entryentity");
                for (DynamicObject entry : entryentity) {
                    String materiel = entry.getString("u442_materielfield");
                    String unit = entry.getString("u442_unitfield");
                    int qty = entry.getInt("u442_qtyfield");
                }
            }
            this.getView().showMessage("BusinessDataServiceHelper 执行完成");
        } else if ("u442_query".equals(itemKey)) {
            for (Object row : rows) {
                Object pk = ((DynamicObject) row).getPkValue();
                if (pk == null) continue;

                // QueryServiceHelper 方式
                String selectFields = "id,billno,entryentity.u442_materielfield,entryentity.u442_unitfield,entryentity.u442_qtyfield";
                DynamicObjectCollection queryResults = QueryServiceHelper.query("u442_caigoubiao", selectFields, new QFilter("id", QCP.equals, pk).toArray());
                for (DynamicObject r : queryResults) {
                    String materiel = r.getString("entryentity.u442_materielfield");
                    String unit = r.getString("entryentity.u442_unitfield");
                    int qty = r.getInt("entryentity.u442_qtyfield");
                }
            }
            this.getView().showMessage("QueryServiceHelper 执行完成");
        }
    }
}
