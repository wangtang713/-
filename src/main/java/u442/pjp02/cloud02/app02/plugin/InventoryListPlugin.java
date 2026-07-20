package u442.pjp02.cloud02.app02.plugin;

import kd.bos.entity.datamodel.events.PackageDataEvent;
import kd.bos.list.plugin.AbstractListPlugin;
import kd.sdk.plugin.Plugin;

import java.util.HashMap;
import java.util.Map;

/**
 * 库存单列表插件 - 库存数量条件颜色
 *
 * packageData：在列表渲染每个单元格时触发
 * 当库存数量 = 0 时 → 黄色(#FFFF00)
 * 当库存数量 ≤ 10 时 → 红色(#FF0000)
 *
 * 注意：FIELD_QTY 需要替换为库存数量字段的实际标识
 */
public class InventoryListPlugin extends AbstractListPlugin implements Plugin {
    private static final String FIELD_QTY = "u442_bulidqty";

    @Override
    public void packageData(PackageDataEvent e) {
        String colKey = e.getColKey();
        if (!FIELD_QTY.equals(colKey)) return;
        Object value = e.getRowData().get(FIELD_QTY);
        if (value == null) return;
        double qty = ((Number) value).doubleValue();
        Map<String, Object> fmt = new HashMap<>();
        if (qty == 0) {
            fmt.put("foreColor", "#FFFF00");
        } else if (qty <= 10) {
            fmt.put("foreColor", "#FF0000");
        }
        if (!fmt.isEmpty()) {
            e.setCellFmtMap(fmt);
        }
    }
}
