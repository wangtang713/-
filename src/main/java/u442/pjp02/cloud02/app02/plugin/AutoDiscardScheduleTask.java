package u442.pjp02.cloud02.app02.plugin;

import kd.bos.context.RequestContext;
import kd.bos.dataentity.entity.DynamicObject;
import kd.bos.dataentity.entity.DynamicObjectCollection;
import kd.bos.exception.KDException;
import kd.bos.message.api.ShortMessageInfo;
import kd.bos.notification.NotificationBody;
import kd.bos.notification.NotificationFormInfo;
import kd.bos.orm.query.QCP;
import kd.bos.orm.query.QFilter;
import kd.bos.schedule.api.Task;
import kd.bos.servicehelper.BusinessDataServiceHelper;
import kd.bos.servicehelper.QueryServiceHelper;
import kd.bos.servicehelper.message.MessageServiceHelper;
import kd.bos.servicehelper.notification.NotificationServiceHelper;
import kd.bos.servicehelper.user.UserServiceHelper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 调度任务 - 自动废弃逾期未领取的领用单
 *
 * 每天9点执行：
 * 1. 查询审核通过超过5天的领用单
 * 2. 废弃单据 + 返还库存 + 实际领取数量置0
 * 3. 通知申请人（消息中心 + 短信）
 */
public class AutoDiscardScheduleTask implements Task {

    private static final String FORM_ID = "u442_helper";
    private static final String ENTRY_ENTITY = "u442_helperentry";
    private String taskId;

    @Override
    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    @Override
    public void execute(RequestContext context, Map<String, Object> params) throws KDException {
        try {
            LocalDateTime deadline = LocalDateTime.now().minusDays(5);
            DynamicObjectCollection bills = QueryServiceHelper.query(FORM_ID,
                    "id,billno,auditor",
                    new QFilter[]{
                            new QFilter("billstatus", QCP.equals, "已审核"),
                            new QFilter("createtime", QCP.less_equals, Date.from(deadline.atZone(ZoneId.systemDefault()).toInstant()))
                    });
            if (bills == null || bills.size() == 0) return;

            for (DynamicObject bill : bills) {
                DynamicObject fullBill = BusinessDataServiceHelper.loadSingle(bill.getPkValue(), FORM_ID);
                if (fullBill != null) {
                    processBill(fullBill);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("自动废弃任务执行失败", e);
        }
    }

    private void processBill(DynamicObject bill) {
        try {
            String billno = bill.getString("billno");
            Long auditor = bill.getLong("auditor");

            DynamicObjectCollection entries = bill.getDynamicObjectCollection(ENTRY_ENTITY);
            List<String> itemNames = new ArrayList<>();
            BigDecimal totalQty = BigDecimal.ZERO;

            if (entries != null) {
                for (DynamicObject entry : entries) {
                    DynamicObject item = entry.getDynamicObject("u442_helpthing");
                    Object qty = entry.get("u442_helpqty");
                    if (item != null && qty instanceof Number) {
                        Object itemPk = item.getPkValue();
                        if (itemPk != null) {
                            addStockBack(itemPk, ((Number) qty).intValue());
                        }
                        String itemName = item.getString("name");
                        if (itemName != null) itemNames.add(itemName);
                    }
                    if (qty instanceof BigDecimal) {
                        totalQty = totalQty.add((BigDecimal) qty);
                    }
                    entry.set("u442_helpamount", BigDecimal.ZERO);
                }
            }

            bill.set("billstatus", "已废弃");
            BusinessDataServiceHelper.save(bill.getDataEntityType(), new DynamicObject[]{bill});

            if (auditor != null) {
                String itemNameStr = itemNames.isEmpty() ? "" : String.join("、", itemNames);
                String msg = String.format(
                        "亲爱的员工，你所提交的办公用品领用申请单%s，领取物品为：%s，领取数量为：%s，因超过领用期限已自动废弃，如还需领用，请重新发起申请！",
                        billno, itemNameStr, totalQty.toString());
                sendNotification(auditor, msg);
            }
        } catch (Exception e) {
            System.err.println("废弃单据失败: " + bill.getString("billno") + " - " + e.getMessage());
        }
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

    private void sendNotification(Long userId, String message) {
        try {
            NotificationBody body = new NotificationBody();
            body.setTitle("物品领用逾期废弃通知");
            body.setContent(message);
            NotificationFormInfo notif = new NotificationFormInfo();
            notif.setNotification(body);
            List<String> userIds = new ArrayList<>();
            userIds.add(String.valueOf(userId));
            NotificationServiceHelper.sendNotification(userIds, notif);

            Map<String, Object> userInfo = UserServiceHelper.getUserInfoByID(userId);
            if (userInfo != null) {
                String phone = (String) userInfo.get("mobilephone");
                if (phone == null || phone.isEmpty()) {
                    phone = (String) userInfo.get("mobile");
                }
                if (phone != null && !phone.isEmpty()) {
                    List<String> phones = new ArrayList<>();
                    phones.add(phone);
                    ShortMessageInfo sms = new ShortMessageInfo();
                    sms.setMessage(message);
                    sms.setPhone(phones);
                    MessageServiceHelper.sendShortMessage(sms);
                }
            }
        } catch (Exception e) {
            System.err.println("发送通知失败: " + e.getMessage());
        }
    }

    @Override
    public void stop() throws KDException {
    }
}
