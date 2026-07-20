package u442.pjp02.cloud02.app02.plugin;

import kd.bos.dataentity.entity.DynamicObject;
import kd.bos.dataentity.entity.DynamicObjectCollection;
import kd.bos.form.IFormView;
import kd.bos.form.control.Button;
import kd.bos.form.plugin.AbstractFormPlugin;
import kd.bos.message.api.EmailInfo;
import kd.bos.orm.query.QCP;
import kd.bos.orm.query.QFilter;
import kd.bos.servicehelper.BusinessDataServiceHelper;
import kd.bos.servicehelper.QueryServiceHelper;
import kd.bos.servicehelper.message.MessageServiceHelper;
import kd.bos.servicehelper.user.UserServiceHelper;
import kd.sdk.plugin.Plugin;

import java.util.ArrayList;
import java.util.EventObject;
import java.util.List;
import java.util.Map;

/**
 * 动态表单插件 - 新增物品申请确认
 *
 * 点击确定按钮时：
 * 1. 向库存管理员发送邮件（含物品资料附件）
 * 2. 关闭当前动态表单及父表单（新增物品申请 + 登记单）
 */
public class RequestItemFormPlugin extends AbstractFormPlugin implements Plugin {

    // TODO: 替换为实际角色编号
    private static final String ROLE_NUMBER = "InventoryManager";

    @Override
    public void registerListener(EventObject e) {
        super.registerListener(e);
        Button btn = this.getView().getControl("btnok");
        if (btn != null) {
            btn.addClickListener(this);
        }
    }

    @Override
    public void click(EventObject evt) {
        if (evt.getSource() instanceof Button) {
            Button btn = (Button) evt.getSource();
            if ("btnok".equals(btn.getKey())) {
                handleConfirm();
                return;
            }
        }
        super.click(evt);
    }

    private void handleConfirm() {
        try {
            // 1. 获取表单数据
            String itemName = (String) this.getModel().getValue("u442_newname");
            DynamicObjectCollection attachments = null;
            try {
                attachments = (DynamicObjectCollection) this.getModel().getValue("u442_newfill");
            } catch (Exception ignored) {
            }

            // 2. 构造邮件内容
            String content = "您好，有新的物品需要维护：\n\n"
                    + "物品名称：" + itemName + "\n"
                    + "请尽快维护该物品的基础资料。\n"
                    + "详细资料请查看附件。";

            EmailInfo email = new EmailInfo();
            email.setTitle("物品维护通知 - " + itemName);
            email.setContent(content);
            email.setReceiver(getInventoryManagerEmails());
            // TODO: 从 u442_newfill 附件字段读取文件字节添加：
            // attachments = (DynamicObjectCollection) this.getModel().getValue("u442_newfill");
            // 遍历 attachments，用 AttachmentServiceHelper.getAttachmentInfoByAttPk 获取文件ID
            // 再用文件服务读取字节 setAttachments(bytesList) / setAttachmentNames(nameList)

            // 3. 发送邮件
            MessageServiceHelper.sendEmail(email);

            // 4. 关闭当前表单及父表单
            IFormView parent = this.getView().getParentView();
            if (parent != null) {
                IFormView grandParent = parent.getParentView();
                if (grandParent != null) {
                    grandParent.close();
                }
                parent.close();
            }
            this.getView().close();

        } catch (Exception ex) {
            this.getView().showMessage("发送失败：" + ex.getMessage());
        }
    }

    private List<String> getInventoryManagerEmails() {
        List<String> emails = new ArrayList<>();
        String[] roleEntities = {"role", "sec_role", "T_Sec_Role"};
        for (String entity : roleEntities) {
            try {
                DynamicObject role = BusinessDataServiceHelper.loadSingle(entity,
                        new QFilter[]{new QFilter("number", QCP.equals, ROLE_NUMBER)});
                if (role != null) {
                    Object roleId = role.getPkValue();
                    String[] entryEntities = {"roleentry", "sec_roleentry", "T_Sec_RoleEntry"};
                    for (String entryEntity : entryEntities) {
                        try {
                            DynamicObjectCollection members = QueryServiceHelper.query(entryEntity, "userid",
                                    new QFilter[]{new QFilter("roleid", QCP.equals, roleId)});
                            if (members != null && members.size() > 0) {
                                for (DynamicObject member : members) {
                                    Object userId = member.get("userid");
                                    if (userId instanceof Number) {
                                        Map<String, Object> userInfo = UserServiceHelper.getUserInfoByID(((Number) userId).longValue());
                                        if (userInfo != null) {
                                            String email = (String) userInfo.get("email");
                                            if (email != null && !email.isEmpty()) {
                                                emails.add(email);
                                            }
                                        }
                                    }
                                }
                                return emails;
                            }
                        } catch (Exception ignored) {}
                    }
                    break;
                }
            } catch (Exception ignored) {}
        }
        return emails;
    }
}
