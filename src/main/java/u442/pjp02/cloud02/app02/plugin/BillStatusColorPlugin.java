package u442.pjp02.cloud02.app02.plugin;

import kd.bos.bill.AbstractBillPlugIn;
import kd.bos.dataentity.entity.DynamicObject;
import kd.bos.dataentity.entity.DynamicObjectCollection;
import kd.bos.entity.datamodel.events.PropertyChangedArgs;
import kd.bos.orm.query.QCP;
import kd.bos.orm.query.QFilter;
import kd.bos.servicehelper.BusinessDataServiceHelper;
import kd.bos.servicehelper.QueryServiceHelper;
import kd.bos.servicehelper.user.UserServiceHelper;
import kd.sdk.plugin.Plugin;

import java.util.EventObject;
import java.util.HashMap;
import java.util.Map;

public class BillStatusColorPlugin extends AbstractBillPlugIn implements Plugin {

    private static final String FIELD_REGISTRANT = "u442_write";
    private static final String FIELD_PHONE = "u442_writephone";
    private static final String FIELD_DEPT = "u442_writedepartment";
    private static final String FIELD_COMPANY = "u442_writecompany";

    private static final String ROLE_NUMBER = "PW-00000001";
    private static final String BTN_AUDIT = "bar_audit";
    private static final String BTN_STOCK_IN = "u442_baritemap";

    @Override
    public void afterCreateNewData(EventObject e) {
        fillRegistrantInfo();
        updateButtonVisibility();
    }

    @Override
    public void afterBindData(EventObject e) {
        fillRegistrantInfo();
        updateStatusColor();
        updateButtonVisibility();
    }

    private void updateButtonVisibility() {
        try {
            boolean isManager = isInventoryManager();
            Object status = this.getModel().getValue("billstatus");
            String billStatus = status == null ? "" : status.toString();
            boolean auditVisible = isManager && "B".equals(billStatus);
            boolean stockInVisible = isManager && "C".equals(billStatus);
            this.getView().setVisible(auditVisible, BTN_AUDIT);
            this.getView().setVisible(stockInVisible, BTN_STOCK_IN);
        } catch (Exception ignored) {}
    }

    private boolean isInventoryManager() {
        try {
            long userId = UserServiceHelper.getCurrentUserId();
            DynamicObjectCollection roles = QueryServiceHelper.query("sec_userrole",
                    "id",
                    new QFilter[]{
                            new QFilter("userid", QCP.equals, userId),
                            new QFilter("roleid.number", QCP.equals, ROLE_NUMBER)
                    });
            return roles != null && roles.size() > 0;
        } catch (Exception ignored) {}
        return false;
    }

    @Override
    public void propertyChanged(PropertyChangedArgs e) {
        String propName = e.getProperty().getName();
        if (FIELD_REGISTRANT.equals(propName)) {
            fillRegistrantInfo();
        } else if ("billstatus".equals(propName)) {
            updateButtonVisibility();
            updateStatusColor();
        }
    }

    // ========== 自动填充：根据登记人带出联系方式、部门、公司 ==========

    private void fillRegistrantInfo() {
        try {
            Object registrant = this.getModel().getValue(FIELD_REGISTRANT);
            if (registrant == null) return;

            Object personId;
            if (registrant instanceof DynamicObject) {
                personId = ((DynamicObject) registrant).getPkValue();
            } else {
                personId = registrant;
            }
            if (personId == null) return;

            long pid = ((Number) personId).longValue();

            DynamicObject person = loadPerson(pid);
            if (person == null) return;

            String phone = person.getString("mobile");
            if (phone == null || phone.isEmpty()) {
                phone = person.getString("phone");
            }
            if (phone != null && !phone.isEmpty()) {
                this.getModel().setValue(FIELD_PHONE, phone);
            }

            DynamicObject emp = person.getDynamicObject("empinfo");
            if (emp != null) {
                DynamicObject dept = emp.getDynamicObject("primaryOrg");
                if (dept != null) {
                    this.getModel().setValue(FIELD_DEPT, dept.getString("id"));
                }
                DynamicObject company = emp.getDynamicObject("company");
                if (company != null) {
                    this.getModel().setValue(FIELD_COMPANY, company.getString("id"));
                }
            }
        } catch (Exception e) {
            this.getView().showMessage("自动填充出错：" + e.getMessage());
        }
    }

    private DynamicObject loadPerson(long pid) {
        try {
            return BusinessDataServiceHelper.loadSingle(pid, "bd_person",
                    "id,mobile,phone,empinfo.primaryOrg,empinfo.company");
        } catch (Exception ignored) {}
        try {
            DynamicObjectCollection persons = QueryServiceHelper.query("bd_person",
                    "id,mobile,phone,empinfo.primaryOrg,empinfo.company",
                    new QFilter[]{new QFilter("id", QCP.equals, pid)});
            if (persons != null && persons.size() > 0) return persons.get(0);
        } catch (Exception ignored) {}
        try {
            DynamicObjectCollection persons = QueryServiceHelper.query("person",
                    "id,mobile,phone,empinfo.primaryOrg,empinfo.company",
                    new QFilter[]{new QFilter("id", QCP.equals, pid)});
            if (persons != null && persons.size() > 0) return persons.get(0);
        } catch (Exception ignored) {}
        return null;
    }

    // ========== 颜色：单据状态不同值显示不同颜色 ==========

    private void updateStatusColor() {
        try {
            Object val = this.getModel().getValue("u442_writtbill");
            String status = val == null ? "" : val.toString();

            String color = getStatusColor(status);

            Map<String, Object> props = new HashMap<>();
            props.put("foreColor", color);
            this.getView().updateControlMetadata("u442_writtbill", props);
        } catch (Exception ignored) {
        }
    }

    private String getStatusColor(String status) {
        switch (status) {
            case "A":       return "#999999";
            case "B":       return "#0066CC";
            case "C":       return "#00AA00";
            case "已入库":   return "#CC0000";
            default:        return "#000000";
        }
    }

}
