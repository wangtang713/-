package u442.pjp02.cloud02.app02.plugin;

import kd.bos.bill.AbstractBillPlugIn;
import kd.bos.bill.BillShowParameter;
import kd.bos.bill.OperationStatus;
import kd.bos.dataentity.entity.DynamicObject;
import kd.bos.dataentity.entity.DynamicObjectCollection;
import kd.bos.entity.datamodel.events.PropertyChangedArgs;
import kd.bos.form.ConfirmCallBackListener;
import kd.bos.form.ConfirmTypes;
import kd.bos.form.control.events.ItemClickEvent;
import kd.bos.form.MessageBoxOptions;
import kd.bos.form.MessageBoxResult;
import kd.bos.form.ShowType;
import kd.bos.form.events.MessageBoxClosedEvent;
import kd.bos.form.field.BasedataEdit;
import kd.bos.form.field.events.BeforeF7SelectEvent;
import kd.bos.form.field.events.BeforeF7SelectListener;
import kd.bos.list.ListFilterParameter;
import kd.bos.list.ListShowParameter;
import kd.bos.orm.query.QCP;
import kd.bos.orm.query.QFilter;
import kd.bos.servicehelper.BusinessDataServiceHelper;
import kd.bos.servicehelper.QueryServiceHelper;
import kd.bos.servicehelper.user.UserServiceHelper;
import kd.sdk.plugin.Plugin;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.EventObject;

/**
 * 领用单插件 - 自动生成单号、默认申请人、填充联系方式/部门/公司、物品分类联动、F7过滤、库存校验
 *
 * afterCreateNewData：
 * 1. 生成单号 Apply-yyyyMMdd-xxxx（当天流水号，4位）
 * 2. 申请人(auditor)默认设为当前登录用户
 * 3. 联系方式(u442_helperway)自动取当前用户的手机号(mobilephone)
 * 4. 申请人部门(u442_helperdepartment)自动取用户的主职部门(primaryOrg)
 * 5. 申请公司(u442_helpercompany)自动取用户所在公司(company)
 *
 * propertyChanged：
 * - u442_helpthing 变化 → 自动带出物品分类(u442_helpcategory)和计量单位(fk_u442_helpunit)
 * - u442_helpcategory 变化 → 清空物品 u442_helpthing
 * - u442_helpqty 变化 → 校验库存：不足时弹确认框，无库存时弹提示
 *
 * beforeF7Select：物品F7弹窗时
 * - 按 u442_helpcategory 过滤
 * - 不显示本单据已选过的物品
 */
public class ApplyBillNoPlugin extends AbstractBillPlugIn implements Plugin, BeforeF7SelectListener {
    private static final String ENTRY_ENTITY = "u442_helperentry";
    private boolean autoSettingCategory;
    private boolean autoSettingQty;
    private boolean autoSettingAmount;
    private int confirmRow;

    @Override
    public void registerListener(EventObject e) {
        super.registerListener(e);
        BasedataEdit field = (BasedataEdit) this.getView().getControl("u442_helpthing");
        if (field != null) {
            field.addBeforeF7SelectListener(this);
        }
        addItemClickListeners("fk_u442_helpamount");
    }

    @Override
    public void itemClick(ItemClickEvent e) {
        if (!"fk_u442_helpamount".equals(e.getItemKey())) return;
        Object rowObj = e.getParamsMap() != null ? e.getParamsMap().get("rowIndex") : null;
        int row = rowObj instanceof Integer ? (Integer) rowObj : 0;
        DynamicObject item = (DynamicObject) this.getModel().getValue("u442_helpthing", row);
        if (item == null) {
            this.getView().showMessage("请先选择物品");
            return;
        }
        String invEntity = "u442_inventory";
        String invItemField = "u442_bulidthing";
        DynamicObjectCollection invs = QueryServiceHelper.query(invEntity, "id",
                new QFilter[]{new QFilter(invItemField, QCP.equals, item.getPkValue())});
        if (invs == null || invs.size() == 0) {
            this.getView().showMessage("该物品没有入过库，无法查询库存");
            return;
        }
        BillShowParameter param = new BillShowParameter();
        param.setFormId(invEntity);
        param.getOpenStyle().setShowType(ShowType.Modal);
        param.setPkId(invs.get(0).getPkValue());
        param.setStatus(OperationStatus.VIEW);
        getView().showForm(param);
    }

    @Override
    public void beforeF7Select(BeforeF7SelectEvent e) {
        String propName = e.getProperty().getName();
        if (!"u442_helpthing".equals(propName)) return;
        DynamicObject category = (DynamicObject) this.getModel().getValue("u442_helpcategory");
        ListShowParameter param = (ListShowParameter) e.getFormShowParameter();
        if (param == null) return;
        ListFilterParameter filterParam = param.getListFilterParameter();
        if (filterParam == null) {
            filterParam = new ListFilterParameter();
            param.setListFilterParameter(filterParam);
        }
        if (category != null) {
            Object catId = category.getPkValue();
            if (catId != null) {
                filterParam.setFilter(new QFilter("FCategoryId", QCP.equals, catId));
            }
        }
        int currentRow = e.getRow();
        DynamicObjectCollection entries = this.getModel().getDataEntity().getDynamicObjectCollection(ENTRY_ENTITY);
        if (entries != null) {
            for (int i = 0; i < entries.size(); i++) {
                if (i == currentRow) continue;
                DynamicObject item = entries.get(i).getDynamicObject("u442_helpthing");
                if (item != null && item.getPkValue() != null) {
                    e.addCustomQFilter(new QFilter("id", QCP.not_equals, item.getPkValue()));
                }
            }
        }
    }

    @Override
    public void afterCreateNewData(EventObject e) {
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "Apply-" + dateStr + "-";
        int count = QueryServiceHelper.queryPrimaryKeys(
                this.getModel().getDataEntityType().getName(),
                new QFilter[] { new QFilter("billno", QCP.like, prefix + "%") },
                "billno desc",
                0
        ).size();
        String billno = prefix + String.format("%04d", count + 1);
        this.getModel().setValue("billno", billno);

        autoSettingCategory = false;
        autoSettingQty = false;
        autoSettingAmount = false;
        long userId = UserServiceHelper.getCurrentUserId();
        this.getModel().setValue("auditor", userId);
        DynamicObject user = BusinessDataServiceHelper.loadSingle(userId, "bos_user");
        if (user != null) {
            try {
                String phone = (String) user.get("mobilephone");
                if (phone != null && !phone.isEmpty()) {
                    this.getModel().setValue("u442_helperway", phone);
                }
            } catch (Exception ignored) {
                try {
                    String phone = (String) user.get("mobile");
                    if (phone != null && !phone.isEmpty()) {
                        this.getModel().setValue("u442_helperway", phone);
                    }
                } catch (Exception ignored2) {}
            }
            try {
                Object personId = user.get("person");
                if (personId == null) personId = user.get("person_id");
                if (personId != null && personId instanceof Number) {
                    fillDeptAndCompany(((Number) personId).longValue());
                }
            } catch (Exception ignored) {}
        }
    }

    private void fillDeptAndCompany(long personId) {
        try {
            DynamicObject person = loadPerson(personId);
            if (person == null) return;
            DynamicObject emp = person.getDynamicObject("empinfo");
            if (emp != null) {
                DynamicObject dept = emp.getDynamicObject("primaryOrg");
                if (dept != null) {
                    this.getModel().setValue("u442_helperdepartment", dept.getPkValue());
                }
                DynamicObject company = emp.getDynamicObject("company");
                if (company != null) {
                    this.getModel().setValue("u442_helpercompany", company.getPkValue());
                }
            }
        } catch (Exception ignored) {}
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

    @Override
    public void propertyChanged(PropertyChangedArgs e) {
        String field = e.getProperty().getName();
        int row = e.getChangeSet()[0].getRowIndex();
        if ("u442_helpthing".equals(field)) {
            Object newVal = e.getChangeSet()[0].getNewValue();
            if (newVal instanceof DynamicObject) {
                DynamicObject item = (DynamicObject) newVal;
                DynamicObject category = null;
                String[] catFields = {"FCategoryId", "fk_u442_helpcategory", "group", "u442_categoryid"};
                for (String f : catFields) {
                    try {
                        category = item.getDynamicObject(f);
                        if (category != null) break;
                    } catch (Exception ignored) {}
                }
                if (category != null) {
                    autoSettingCategory = true;
                    this.getModel().setValue("u442_helpcategory", category, row);
                    autoSettingCategory = false;
                }
                Object unit = null;
                String[] unitFields = {"FBaseUnitId", "baseunit", "baseUnitId", "u442_baseunit"};
                for (String f : unitFields) {
                    try {
                        unit = item.get(f);
                        if (unit != null) break;
                    } catch (Exception ignored) {}
                }
                if (unit != null) {
                    this.getModel().setValue("fk_u442_helpunit", unit, row);
                }
            }
        } else if ("u442_helpcategory".equals(field) && !autoSettingCategory) {
            this.getModel().setValue("u442_helpthing", null, row);
        } else if ("u442_helpqty".equals(field) && !autoSettingQty) {
            validateQty(row);
        } else if ("u442_helpamount".equals(field) && !autoSettingAmount) {
            validateAmount(row);
        }
    }

    private void syncAmount(int row) {
        Object qty = this.getModel().getValue("u442_helpqty", row);
        if (qty instanceof BigDecimal && ((BigDecimal) qty).compareTo(BigDecimal.ZERO) > 0) {
            autoSettingAmount = true;
            this.getModel().setValue("u442_helpamount", qty, row);
            autoSettingAmount = false;
        }
    }

    private void validateAmount(int row) {
        Object amtObj = this.getModel().getValue("u442_helpamount", row);
        Object qtyObj = this.getModel().getValue("u442_helpqty", row);
        if (!(amtObj instanceof BigDecimal) || !(qtyObj instanceof BigDecimal)) return;
        BigDecimal amount = (BigDecimal) amtObj;
        BigDecimal qty = (BigDecimal) qtyObj;
        if (amount.compareTo(BigDecimal.ZERO) <= 0 || amount.compareTo(qty) > 0) {
            this.getView().showMessage("实际领取数量必须大于0且不超过申请数量");
            autoSettingAmount = true;
            this.getModel().setValue("u442_helpamount", null, row);
            autoSettingAmount = false;
        }
    }

    private void validateQty(int row) {
        if (this.getView().getFormShowParameter().getStatus() != OperationStatus.ADDNEW) return;
        Object qtyObj = this.getModel().getValue("u442_helpqty", row);
        if (!(qtyObj instanceof BigDecimal)) return;
        BigDecimal reqQty = (BigDecimal) qtyObj;
        if (reqQty.compareTo(BigDecimal.ZERO) <= 0) return;
        DynamicObject item = (DynamicObject) this.getModel().getValue("u442_helpthing", row);
        if (item == null) return;

        String invEntity = "u442_inventory";
        String invQtyField = "u442_bulidqty";
        String invItemField = "u442_bulidthing";

        BigDecimal stockQty = BigDecimal.ZERO;
        DynamicObjectCollection invs = QueryServiceHelper.query(invEntity, invQtyField,
                new QFilter[]{new QFilter(invItemField, QCP.equals, item.getPkValue())});
        if (invs != null && invs.size() > 0) {
            Object val = invs.get(0).get(invQtyField);
            if (val instanceof BigDecimal) stockQty = (BigDecimal) val;
        }

        // TODO: 替换为当前单据实体名称（如果需要在流程中的申请单中排除）
        String curEntity = this.getModel().getDataEntityType().getName();
        BigDecimal pendingQty = BigDecimal.ZERO;
        DynamicObjectCollection pendings = QueryServiceHelper.query(curEntity, "u442_helpqty",
                new QFilter[]{new QFilter("u442_helpthing", QCP.equals, item.getPkValue()),
                        new QFilter("billstatus", QCP.not_equals, "已审核")});
        if (pendings != null) {
            for (DynamicObject p : pendings) {
                Object v = p.get("u442_helpqty");
                if (v instanceof BigDecimal) pendingQty = pendingQty.add((BigDecimal) v);
            }
        }

        BigDecimal available = stockQty.subtract(pendingQty);
        if (available.compareTo(BigDecimal.ZERO) <= 0) {
            this.getView().showMessage("该物品没有库存，请联系库存管理员或稍后再申请");
            autoSettingQty = true;
            this.getModel().setValue("u442_helpqty", null, row);
            this.getModel().setValue("u442_helpamount", null, row);
            autoSettingQty = false;
            return;
        }
        if (reqQty.compareTo(available) > 0) {
            confirmRow = row;
            BigDecimal finalAvailable = available;
            this.getView().showConfirm("库存不足。是否只领用剩余数量？", "库存不足",
                    MessageBoxOptions.YesNo, ConfirmTypes.Default,
                    new ConfirmCallBackListener() {
                        @Override
                        public void confirmCallBack(MessageBoxClosedEvent evt) {
                            if (evt.getResult() == MessageBoxResult.Yes) {
                                autoSettingQty = true;
                                getModel().setValue("u442_helpqty", finalAvailable, confirmRow);
                                autoSettingQty = false;
                                syncAmount(confirmRow);
                            } else {
                                autoSettingQty = true;
                                getModel().setValue("u442_helpqty", null, confirmRow);
                                getModel().setValue("u442_helpamount", null, confirmRow);
                                autoSettingQty = false;
                            }
                        }
                    });
        } else {
            syncAmount(row);
        }
    }
}
