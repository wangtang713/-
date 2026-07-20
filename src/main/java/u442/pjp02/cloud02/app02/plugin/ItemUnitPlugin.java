package u442.pjp02.cloud02.app02.plugin;

import kd.bos.bill.AbstractBillPlugIn;
import kd.bos.dataentity.entity.DynamicObject;
import kd.bos.entity.datamodel.events.PropertyChangedArgs;
import kd.bos.form.ClientProperties;
import kd.sdk.plugin.Plugin;
import java.math.BigDecimal;

/**
 * 物品新增申请插件 - 物品单位联动、金额计算、附件必录控制
 *
 * propertyChanged：
 *   - u442_writthing → 自动带出物品的默认单位(FBaseUnitId)到 u442_writthingset
 *   - u442_writqty / u442_writprice → 计算金额 u442_writamount = 数量 × 单价
 *   - u442_writesourcetype → 值为"购买"时设置 u442_writattachment 为必录
 */
public class ItemUnitPlugin extends AbstractBillPlugIn implements Plugin {
    @Override
    public void propertyChanged(PropertyChangedArgs e) {
        String field = e.getProperty().getName();
        if ("u442_writthing".equals(field)) {
            handleUnitChange(e);
        } else if ("u442_writqty".equals(field) || "u442_writprice".equals(field)) {
            calcAmount();
        } else if ("u442_writesourcetype".equals(field)) {
            handleSourceTypeChange(e);
        }
    }

    private void handleUnitChange(PropertyChangedArgs e) {
        Object newVal = e.getChangeSet()[0].getNewValue();
        if (newVal instanceof DynamicObject) {
            DynamicObject thing = (DynamicObject) newVal;
            Object unit = null;
            String[] unitFields = {"FBaseUnitId", "baseunit", "baseUnitId", "u442_baseunit"};
            for (String f : unitFields) {
                try {
                    unit = thing.get(f);
                    if (unit != null) break;
                } catch (Exception ignored) {}
            }
            try {
                this.getModel().setValue("u442_thing", unit);
            } catch (Exception ignored) {}
        }
    }

    private void calcAmount() {
        Object qtyObj = null;
        Object priceObj = null;
        try { qtyObj = this.getModel().getValue("u442_writqty"); } catch (Exception ignored) {}
        try { priceObj = this.getModel().getValue("u442_writprice"); } catch (Exception ignored) {}
        if (qtyObj instanceof BigDecimal && priceObj instanceof BigDecimal) {
            BigDecimal qty = (BigDecimal) qtyObj;
            BigDecimal price = (BigDecimal) priceObj;
            if (qty.compareTo(BigDecimal.ZERO) > 0 && price.compareTo(BigDecimal.ZERO) > 0) {
                try { this.getModel().setValue("u442_writamount", qty.multiply(price)); } catch (Exception ignored) {}
            }
        }
    }

    private void handleSourceTypeChange(PropertyChangedArgs e) {
        Object val = e.getChangeSet()[0].getNewValue();
        boolean required = val instanceof String && "购买".equals(val);
        java.util.HashMap<String, Object> props = new java.util.HashMap<>();
        props.put(ClientProperties.MustInput, required);
        try {
            this.getView().updateControlMetadata("u442_writattachment", props);
        } catch (Exception ignored) {}
    }
}
