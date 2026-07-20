package u442.pjp02.cloud02.app02.plugin.form;

import kd.bos.dataentity.entity.DynamicObject;
import kd.bos.form.events.PreOpenFormEventArgs;
import kd.bos.form.plugin.AbstractFormPlugin;
import kd.bos.servicehelper.BusinessDataServiceHelper;
import kd.bos.servicehelper.user.UserServiceHelper;
import kd.sdk.plugin.Plugin;

import java.util.EventObject;

/**
 * 动态表单插件
 */
public class TextFormPlugin extends AbstractFormPlugin implements Plugin {
    @Override
    public void preOpenForm(PreOpenFormEventArgs e) {
        FromShowParameter fsp= (FromShowParameter) e.getSource();
        fsp.setListentimerElapsed(true);
        if (1 == 1) {
            e.setCancel(true);
            e.setCancelMessage("对不起，您无权访问此页面");
        }else {
            fsp.setCaption("hello world");
        }
        super.preOpenForm(e);
    }

    @Override
    public void afterCreateNewData(EventObject e) {
this.getModel().setValue("","");
        long currentUserId = UserServiceHelper.getCurrentUserId();
        this.getModel().setValue("",currentUserId);
        DynamicObject user = BusinessDataServiceHelper.loadSingle(currentUserId, "");
        this.getModel().setValue("",user);
        this.getModel().setValue("",10,0);
        super.afterCreateNewData(e);
    }

    @Override
    public void afterBindData(EventObject e) {
        this.getView().setEnable(false,"");
        super.afterBindData(e);
    }

    private class FromShowParameter {
        public void setListentimerElapsed(boolean b) {
        }

        public void setCaption(String helloWorld) {
        }
    }
}