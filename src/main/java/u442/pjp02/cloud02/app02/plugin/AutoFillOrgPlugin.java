package u442.pjp02.cloud02.app02.plugin;

import kd.bos.bill.AbstractBillPlugIn;
import kd.bos.dataentity.entity.DynamicObject;
import kd.bos.dataentity.entity.DynamicObjectCollection;
import kd.bos.orm.query.QCP;
import kd.bos.orm.query.QFilter;
import kd.bos.servicehelper.BusinessDataServiceHelper;
import kd.bos.servicehelper.QueryServiceHelper;
import kd.bos.servicehelper.user.UserServiceHelper;
import kd.sdk.plugin.Plugin;

import java.util.EventObject;

/**
 * 物品新增申请插件 - 自动填充部门和公司
 *
 * afterCreateNewData：根据当前登录用户 → 人员 → 员工信息 → 获取主部门(primaryOrg)和主公司(company)，
 * 自动填入 u442_writedepartment 和 u442_writecompany 字段
 */
public class AutoFillOrgPlugin extends AbstractBillPlugIn implements Plugin {
    @Override
    public void afterCreateNewData(EventObject e) {
        long userId = UserServiceHelper.getCurrentUserId();
        DynamicObject user = BusinessDataServiceHelper.loadSingle(userId, "bos_user");
        if (user == null) return;
        Object personId = null;
        try {
            personId = user.get("person");
            if (personId == null) personId = user.get("person_id");
        } catch (Exception ignored) {}
        if (personId == null || !(personId instanceof Number)) return;

        DynamicObject person = loadPerson(((Number) personId).longValue());
        if (person == null) return;

        DynamicObject emp = person.getDynamicObject("empinfo");
        if (emp == null) return;
        DynamicObject dept = emp.getDynamicObject("primaryOrg");
        if (dept != null) {
            this.getModel().setValue("u442_writedepartment", dept.getPkValue());
        }
        DynamicObject company = emp.getDynamicObject("company");
        if (company != null) {
            this.getModel().setValue("u442_writecompany", company.getPkValue());
        }
    }

    private DynamicObject loadPerson(long pid) {
        try {
            return BusinessDataServiceHelper.loadSingle(pid, "bd_person",
                    "id,empinfo.primaryOrg,empinfo.company");
        } catch (Exception ignored) {}
        try {
            DynamicObjectCollection persons = QueryServiceHelper.query("bd_person",
                    "id,empinfo.primaryOrg,empinfo.company",
                    new QFilter[]{new QFilter("id", QCP.equals, pid)});
            if (persons != null && persons.size() > 0) return persons.get(0);
        } catch (Exception ignored) {}
        try {
            DynamicObjectCollection persons = QueryServiceHelper.query("person",
                    "id,empinfo.primaryOrg,empinfo.company",
                    new QFilter[]{new QFilter("id", QCP.equals, pid)});
            if (persons != null && persons.size() > 0) return persons.get(0);
        } catch (Exception ignored) {}
        return null;
    }
}
