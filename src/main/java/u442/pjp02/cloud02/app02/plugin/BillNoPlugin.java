package u442.pjp02.cloud02.app02.plugin;

import kd.bos.bill.AbstractBillPlugIn;
import kd.bos.bill.BillShowParameter;
import kd.bos.bill.OperationStatus;
import kd.bos.dataentity.entity.DynamicObject;
import kd.bos.dataentity.entity.DynamicObjectCollection;
import kd.bos.entity.datamodel.events.PropertyChangedArgs;
import kd.bos.form.ShowType;
import kd.bos.form.events.HyperLinkClickEvent;
import kd.sdk.plugin.Plugin;
import org.apache.commons.lang3.StringUtils;

import java.util.EventObject;

/**
 * 库存单插件 - 单据号生成、登记单数据回填、采购发票同步、变更单号超链接查看
 *
 * registerListener：注册 u442_builtchose 点击监听
 * click：点击变更单号 → 模态弹窗打开对应登记单
 * propertyChanged：
 *   - u442_bulidthing → 生成 Inventory-物品编码 的 billno，填充单位
 *   - u442_registration → 回填变更单号，并从登记单单据体同步采购发票附件
 */
public class BillNoPlugin extends AbstractBillPlugIn implements Plugin {
    private static final String REGISTRATION_FORM_ID = "u442_registration";

    @Override
    public void registerListener(EventObject e) {
        super.registerListener(e);
        addClickListeners("u442_builtchose");
    }

    @Override
    public void click(EventObject evt) {
        if (evt instanceof HyperLinkClickEvent) {
            HyperLinkClickEvent hLevt = (HyperLinkClickEvent) evt;
            if ("u442_builtchose".equals(hLevt.getFieldName())) {
                handleOpenChoseForm();
            }
        }
    }

    @Override
    public void propertyChanged(PropertyChangedArgs e) {
        String fieldkey = e.getProperty().getName();
        if (StringUtils.equals( "u442_bulidthing",fieldkey)) {
            handleItemChange(e);
        } else if (StringUtils.equals("u442_registration",fieldkey)){
            handleRegistrationChange(e);
        }
    }

    private void handleItemChange(PropertyChangedArgs e) {
        Object newVal = e.getChangeSet()[0].getNewValue();
        if (newVal instanceof DynamicObject) {
            DynamicObject item = (DynamicObject) newVal;
            String itemCode = (String) item.get("number");
            if (itemCode != null && !itemCode.isEmpty()) {
                this.getModel().setValue("billno", "Inventory-" + itemCode);
            }
            Object unit = null;
            String[] unitFields = {"FBaseUnitId", "baseunit", "baseUnitId", "u442_baseunit"};
            for (String f : unitFields) {
                try {
                    unit = item.get(f);
                    if (unit != null) break;
                } catch (Exception ignored) {}
            }
            this.getModel().setValue("u442_bulidunit", unit);
        }
    }

    private void handleRegistrationChange(PropertyChangedArgs e) {
        Object newVal = e.getChangeSet()[0].getNewValue();
        if (newVal instanceof DynamicObject) {
            DynamicObject registration = (DynamicObject) newVal;
            String billNo = (String) registration.get("billno");
            if (billNo != null && !billNo.isEmpty()) {
                this.getModel().setValue("u442_builtchose", billNo);
            }
            DynamicObjectCollection entries = registration.getDynamicObjectCollection("u442_registrationentry");
            if (entries != null && entries.size() > 0) {
                Object invoice = entries.get(0).get("u442_builtattachment");
                if (invoice != null) {
                    this.getModel().setValue("u442_writattachment", invoice);
                }
            }
        }
    }

    private void handleOpenChoseForm() {
        DynamicObject registration = (DynamicObject) this.getModel().getValue("u442_registration");
        if (registration == null) return;
        Object pk = registration.getPkValue();
        if (pk == null) return;
        BillShowParameter param = new BillShowParameter();
        param.setFormId(REGISTRATION_FORM_ID);
        param.getOpenStyle().setShowType(ShowType.Modal);
        param.setPkId(pk);
        param.setStatus(OperationStatus.VIEW);
        getView().showForm(param);
    }
}
