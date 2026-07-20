package u442.pjp02.cloud02.app02.business;

import kd.bos.bill.AbstractBillPlugIn;
import kd.sdk.plugin.Plugin;

/**
 * 单据界面插件
 */
public class DemoBillPiugln extends AbstractBillPlugIn implements Plugin {

//    @Override
//    public void preOpenForm(PreOpenFormEventArgs e) {
//        BillShowParameter fsp = (BillShowParameter) e.getSource();
//        fsp.setListentimerElapsed(true);
//        if ((1 != 1)) {
//            e.setCancel(true);
//            e.setCancelMessage("对不起您无权访问此页面");
//        } else {
//            fsp.setCaption("hello world");
//        }
//
//        super.preOpenForm(e);
//    }
//
//
//
//    @Override
//    public void afterCreateNewData(EventObject e) {
//        this.getModel().setValue("U442_nots","U442_textfield1");
//        long currentUserld = UserServiceHelper.getCurrentUserId();
//            this.getModel().setValue("U442_requser",currentUserld);
//        DynamicObject uesr=
//                BusinessDataServiceHelper.loadSingle(currentUserld,"bos_user");
//        this.getModel().setValue("U442_textfield1",user);
//        this.getModel().setValue("U442_qty",10,0);
//        super.afterCreateNewData(e);
//
//    }
//
//    @Override
//    public void afterBindData(EventObject e) {
//        Boolean checkboxfield = (Boolean) this.getModel().getValue("u442_checkboxfield");
//        if(checkboxfield) {
//            this.getView().setEnable(false,new String[]{"",""});
//        }else {
//            this.getView().setEnable(true,new String[]{"",""});
//        }
//        super.afterBindData(e);
//    }
//
//    @Override
//    public void registerListener(EventObject e) {
//        Button lock = this.getView().getControl("u442_lock");
//        lock.addClickListener(this);
//        Button unlock = this.getView().getControl("u442_unlock");
//        unlock.addClickListener(this);
//        super.registerListener(e);
//    }
//
//    @Override
//    public void beforeItemClick(BeforeItemClickEvent tev) {
//        if(evt.getItemKey().equals("u442_baritemap")){
//            DynamicObjectCollection atts=(DynamicObjectCollection) this.getModel().getValue("u442_attachmentfield");
//            if(atts.size()==0){
//                this.getView().showTipNotification("请先上传附件");
//                evt.setCancel(true);
//            }
//        }
//        super.beforeItemClick(evt);
//    }
//
//
//    @Override
//    public void itemClick(ItemClickEvent evt) {
//        super.itemClick(evt);
//    }
//
//    @Override
//    public void click(EventObject evt) {
//        super.click(evt);
//    }
//    @Override
//    public void beforeClick(BeforeClickEvent evt) {
//        super.beforeClick(evt);
//    }
//    @Override//点击按钮。菜单。执行绑定的操着逻辑前，触发此事件
//    public void beforeDoOperation(BeforeDoOperationEventArgs args) {
//        super.beforeDoOperation(args);
//    }
//
//    @Override//操作触发后不论成功与否都会执行
//    public void afterDoOperation(AfterDoOperationEventArgs afterDoOperationEventArgs) {
//        super.afterDoOperation(afterDoOperationEventArgs);
//    }
//
//    @Override//文本整数等简单类型字段需要开启字段的“即使触发值更新”，并且要鼠标失去焦点；如果是基础资料或者其他复杂字段则更改数据时触发值更新
//    public void propertyChanged(PropertyChangedArgs e) {
//        super.propertyChanged(e);
//    }
//
//    @Override//界面关闭之前触发此事件
//    public void beforeClosed(BeforeClosedEvent e) {
//        super.beforeClosed(e);
//    }
//

//    @Override
//    public void propertyChanged(PropertyChangedArgs e) {
//        // TODO Auto-generated method stub
//        super.propertyChanged(e);
//        //当物品来源渠道为赠送时，显示来源说明字段
//        //申请领用数量大于10则提示节约使用
//        if(e.getProperty().getName().equals("kded_qty")) {
//            if(e.getChangeSet()[0].getNewValue()!=null &&(BigDecimal.valueOf(10).compareTo((BigDecimal) e.getChangeSet()[0].getNewValue())<0)) {
//                this.getView().showTipNotification("请节约使用办公用品哦");
//            }
//
//        }
//    }
//@Override
//public void propertyChanged(PropertyChangedArgs e) {
//    // TODO Auto-generated method stub
//    super.propertyChanged(e);
//    //申请数量大于100则清空申请数量并提示重新填写
//    if(e.getProperty().getName().equals("kded_qty")) {
//        if(e.getChangeSet()[0].getNewValue()!=null &&(BigDecimal.valueOf(100).compareTo((BigDecimal) e.getChangeSet()[0].getNewValue())<0)) {
//            this.getView().showErrorNotification("领用申请数量一次不允许超过100,请重新填写");
//            this.getModel().setValue("kded_qty", null);
//        }
//
//    }
//}
//@Override
//public void propertyChanged(PropertyChangedArgs e) {
//    // TODO Auto-generated method stub
//    super.propertyChanged(e);
//    //当物品来源渠道为赠送时，显示来源说明字段
//    if(e.getProperty().getName().equals("kded_sourcetype")) {
//        FieldTip tishiTip = new FieldTip(FieldTipsLevel.Info,FieldTipsTypes.others,"kded_sourcetype","请尽量填写物品获赠来源信息");
//        if(e.getChangeSet()[0].getNewValue().equals("gived")) {
//            this.getView().setVisible(true, "kded_givenitems");
//            this.getView().showFieldTip(tishiTip);
//        }else{
//            this.getView().setVisible(false, "kded_givenitems");
//            tishiTip.setSuccess(true);
//            this.getView().showFieldTip(tishiTip);
//
//        }
//    }
//}
//public static void main(String[] args) {
//    KDCase.OpType list1 = list;
//
//    System.out.println(list1);
//    boolean flag=true;
//    if (flag) {
//
//    }
//    if (!flag) {
//        System.out.println(flag);
//
//    }
//}

}
