package u442.pjp02.cloud02.app02.plugin.operate;

import kd.bos.dataentity.entity.DynamicObject;
import kd.bos.dataentity.entity.DynamicObjectCollection;
import kd.bos.dataentity.metadata.IDataEntityType;
import kd.bos.entity.ExtendedDataEntity;
import kd.bos.entity.plugin.AbstractOperationServicePlugIn;
import kd.bos.entity.plugin.AddValidatorsEventArgs;
import kd.bos.entity.plugin.PreparePropertysEventArgs;
import kd.bos.entity.plugin.args.AfterOperationArgs;
import kd.bos.entity.plugin.args.BeginOperationTransactionArgs;
import kd.bos.entity.plugin.args.EndOperationTransactionArgs;
import kd.bos.entity.validate.AbstractValidator;
import kd.bos.orm.query.QCP;
import kd.bos.orm.query.QFilter;
import kd.bos.servicehelper.BusinessDataServiceHelper;
import kd.bos.servicehelper.QueryServiceHelper;
import kd.sdk.plugin.Plugin;
import org.apache.poi.hpsf.Date;

public class InventoryOperationServicePlugin extends AbstractOperationServicePlugIn implements Plugin {

    @Override
    public void onPreparePropertys(PreparePropertysEventArgs e) {
        e.getFieldKeys().add("u442_registrationentry");
        e.getFieldKeys().add("billno");
        e.getFieldKeys().add("u442_registration");
        e.getFieldKeys().add("u442_writattachment");
        e.getFieldKeys().add("billstatus");
        e.getFieldKeys().add("u442_writthing");
        e.getFieldKeys().add("u442_writqty");
        e.getFieldKeys().add("u442_builtattachment");
        e.getFieldKeys().add("u442_writtbill");
    }


 ;


    @Override
    public void onAddValidators(AddValidatorsEventArgs e) {
        e.addValidator(new AbstractValidator() {
            @Override
            public void validate() {
                for(ExtendedDataEntity dataEntity:this.getDataEntities()){
                    DynamicObject  bill= dataEntity.getDataEntity();
                    DynamicObjectCollection entries = bill.getDynamicObjectCollection("u442_registrationentry");
                    new StringBuilder();
                    if (entries == null||entries.size()==0) {
                        addErrorMessage(dataEntity,"登记明细不能为空");
                        return ;

                    }
                    for (DynamicObject entry:entries){
                        if (entry.getDynamicObjectCollection("billno") == null) {
                            addErrorMessage(dataEntity,"登记单号不能为空");
                            return;
                        }
                        if (entry.get("u442_writqty") == null) {
                            addErrorMessage(dataEntity,"数量不能为空");
                            return;
                        }
                    }
                }
            }
        });

    }

    @Override
    public void beginOperationTransaction(BeginOperationTransactionArgs e) {
        for (DynamicObject dataEntity : e.getDataEntities()) {
            DynamicObject bill = (DynamicObject) dataEntity.getDataEntityType();
            DynamicObjectCollection entries = bill.getDynamicObjectCollection("u442_registrationentry");
            String billNo = bill.getString("billno");

            for (DynamicObject entry : entries) {
                DynamicObject item = entry.getDynamicObject("u442_writatthing");
                Object qty = entry.get("u442_writqty");
                if (item == null || qty == null) continue;

                // 查库存单
                DynamicObjectCollection invs = QueryServiceHelper.query(
                        "u442_inventory", "id,u442_bulidqty,u442_inventoryentry.id",
                        new QFilter[]{new QFilter("u442_bulidthing", QCP.equals, item.getPkValue())});

                DynamicObject inv;
                if (invs != null && invs.size() > 0) {
                    inv = invs.get(0);
                    Number old = (Number) inv.get("u442_bulidqty");
                    inv.set("u442_bulidqty", old.doubleValue() + ((Number) qty).doubleValue());
                } else {
                    inv = BusinessDataServiceHelper.newDynamicObject("u442_inventory");
                    inv.set("u442_bulidthing", item);
                    inv.set("u442_bulidqty", qty);
                }

                // 写出入库记录
                DynamicObjectCollection invEntries = inv.getDynamicObjectCollection("u442_inventoryentry");
                DynamicObject invEntry = invEntries.addNew();
                invEntry.set("billno", billNo);
                invEntry.set("u442_builtqty", qty);
                invEntry.set("u442_builtdate", new Date());
                invEntry.set("u442_builtcombo", "入库");
                Object invoice = entry.get("u442_builtattachment");
                if (invoice != null) invEntry.set("u442_builtattachment", invoice);

                BusinessDataServiceHelper.save(inv.getDataEntityType(), new DynamicObject[]{inv});
            }

            bill.set("billstatus", "已入库");
            for (DynamicObject e2 : entries) {
                e2.set("u442_writtbill", "已入库");
            }
        }
    }

    @Override
    public void endOperationTransaction(EndOperationTransactionArgs e) {
        for (DynamicObject dataEntity : e.getDataEntities()) {
            IDataEntityType bill = dataEntity.getDataEntityType();
            String billNo = bill.getDBRouteKey();
            System.out.println("入库成功 - 单据号: " + billNo
                    + ", 操作人: " + kd.bos.servicehelper.user.UserServiceHelper.getCurrentUserId()
                    + ", 时间: " + new java.util.Date());
        }
    }
    @Override
    public void afterExecuteOperationTransaction(AfterOperationArgs e) {
        for (DynamicObject dataEntity : e.getDataEntities()) {
            IDataEntityType bill = dataEntity.getDataEntityType();
            String billNo = bill.getDBRouteKey();
        }
        super.afterExecuteOperationTransaction(e);
    }
}
