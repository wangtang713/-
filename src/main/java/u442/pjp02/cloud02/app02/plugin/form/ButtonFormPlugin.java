package u442.pjp02.cloud02.app02.plugin.form;

import kd.bos.form.plugin.AbstractFormPlugin;
import kd.bos.servicehelper.user.UserServiceHelper;
import kd.sdk.plugin.Plugin;

import java.util.EventObject;

/**
 * 标准单据列表插件
 */
public class ButtonFormPlugin extends AbstractFormPlugin implements Plugin {

    private static final String FROM_ID = "u442_registration";
    private static final String ROLE_NUMBER = "PW-00000001";
    private static final String BTN_AUDIT = "bar_audit";
    private static final String BTN_STOCK_IN = "u442_baritemap";


    @Override
    public void registerListener(EventObject e) {
        super.registerListener(e);
    }

    @Override
    public void afterBindData(EventObject e) {
        Object billstatus = this.getModel().getValue("billstatus");
        Object u442Write = this.getModel().getValue("creater");
        long currentUserId = UserServiceHelper.getCurrentUserId();
//        bos_user -> id
        if ("B".equals(billstatus) && ROLE_NUMBER.equals(u442Write)) {
            this.getView().setVisible(true, BTN_AUDIT);
        } else {
            this.getView().setVisible(false, BTN_AUDIT);
        }
        if ("C".equals(billstatus) && ROLE_NUMBER.equals(u442Write)) {
            this.getView().setVisible(true, BTN_STOCK_IN);
        } else {
            this.getView().setVisible(false, BTN_STOCK_IN);
        }
    }


}
