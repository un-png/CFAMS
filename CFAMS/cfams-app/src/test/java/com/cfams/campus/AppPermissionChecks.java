package com.cfams.campus;

import com.cfams.asset.domain.vo.AppAssetRecordVO;
import com.cfams.asset.mapper.AppAssetMapper;
import com.cfams.asset.service.impl.AppAssetServiceImpl;
import com.cfams.attachment.domain.vo.AppAttachmentTargetVO;
import com.cfams.attachment.mapper.AppAttachmentMapper;
import com.cfams.attachment.service.impl.AppAttachmentServiceImpl;
import com.cfams.campus.domain.dto.AppQueryDTO;
import com.cfams.campus.mapper.AppQueryMapper;
import com.cfams.common.core.domain.entity.SysUser;
import com.cfams.common.core.domain.model.LoginUser;
import com.cfams.common.entity.CampusAttachment;
import com.cfams.common.exception.ServiceException;
import com.cfams.framework.web.service.ClientAccessService;
import com.cfams.identity.mapper.AppIdentityMapper;
import com.cfams.identity.service.impl.AppSessionServiceImpl;
import com.cfams.inventory.domain.vo.AppInventoryItemVO;
import com.cfams.inventory.domain.vo.AppInventoryTaskVO;
import com.cfams.inventory.mapper.AppInventoryMapper;
import com.cfams.inventory.service.impl.AppInventoryServiceImpl;
import com.cfams.profile.domain.vo.AppProfileVO;
import com.cfams.profile.service.impl.AppProfileServiceImpl;
import com.cfams.repair.domain.vo.AppRepairVO;
import com.cfams.repair.mapper.AppRepairMapper;
import com.cfams.repair.service.impl.AppRepairServiceImpl;
import com.cfams.system.mapper.SysClientAccessMapper;
import com.github.pagehelper.PageHelper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.*;
import java.time.LocalDateTime;
import java.util.*;

/** 无数据库权限组合回归；真实SQL数据可见性由隔离集成测试验证。 */
public class AppPermissionChecks {
    private static int checks;
    private static final Set<String> grants = new HashSet<>();
    private static boolean assigned = true;
    private static boolean published = true;
    private static boolean enabled = true;

    public static void main(String[] args) throws Exception {
        grants.add("campus:app:login");
        SysUser user = new SysUser();
        user.setUserId(20L);
        user.setUserName("permission-check");
        LoginUser login = new LoginUser(20L, 100L, user, Set.of("*:*:*"));
        login.setClientType("APP");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(login, null, List.of()));
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(
                proxy(HttpServletRequest.class, (m, a) -> {
                    if (m.equals("getParameter")) return switch ((String) a[0]) {
                        case "pageNum" -> "1";
                        case "pageSize" -> "2";
                        default -> null;
                    };
                    return null;
                })));
        AppSessionServiceImpl session = new AppSessionServiceImpl();
        ClientAccessService access = new ClientAccessService();
        inject(access, "sysClientAccessMapper", proxy(SysClientAccessMapper.class, (m, a) -> {
            check(PageHelper.getLocalPage() == null, "auth SQL must precede pagination");
            return m.equals("activePermissions") ? new ArrayList<>(grants) : (enabled ? 1 : 0);
        }));
        inject(session, "clientAccessService", access);
        inject(session, "appid", "checks");
        AppProfileVO profile = new AppProfileVO();
        profile.setPersonType("9");
        AppIdentityMapper identity = proxy(AppIdentityMapper.class, (m, a) -> {
            check(PageHelper.getLocalPage() == null, "identity SQL must precede pagination");
            return switch (m) {
                case "activePermissions" -> new ArrayList<>(grants);
                case "profile" -> profile;
                default -> enabled ? 1 : 0;
            };
        });
        inject(session, "identity", identity);
        grants.addAll(List.of("campus:app:use", "campus:repair:execute", "campus:inventory:execute"));
        check(session.permissions().equals(Set.of("campus:app:login")),
                "legacy business menus cannot grant unknown identity capabilities");
        profile.setPersonType("1");
        check(session.permissions().equals(Set.of("campus:app:login", "campus:app:use")),
                "student cannot gain task execution from legacy menus");
        profile.setPersonType("2");
        check(session.permissions().equals(Set.of("campus:app:login", "campus:app:use", "campus:inventory:execute")),
                "staff gets ordinary and inventory capabilities only");
        profile.setPersonType("3");
        check(session.permissions().equals(Set.of("campus:app:login", "campus:repair:execute")),
                "repairer gets repair capability only");
        grants.removeAll(List.of("campus:app:use", "campus:repair:execute", "campus:inventory:execute"));
        check(session.permissions().contains("campus:repair:execute"),
                "repairer does not need a business menu grant");
        profile.setPersonType(null);
        check(session.permissions().equals(Set.of("campus:app:login")), "missing type grants no business");
        profile.setPersonType("9");
        AppInventoryTaskVO task = new AppInventoryTaskVO();
        task.taskId = 8L;
        task.publishTime = LocalDateTime.now();
        AppQueryMapper query = proxy(AppQueryMapper.class, (m, a) -> {
            return switch (m) {
                case "assets" -> {
                    check(a[1].equals(20L), "asset list ignores supplied user");
                    check(PageHelper.getLocalPage() != null, "business list receives pagination");
                    PageHelper.clearPage();
                    yield List.of();
                }
                case "visible" -> session.permissions().contains("campus:app:use")
                        || (assigned && (session.permissions().contains("campus:repair:execute")
                        || (published && session.permissions().contains("campus:inventory:execute")))) ? 1 : 0;
                case "tasks" -> assigned && published ? List.of(task) : List.of();
                case "assigned" -> assigned ? 1 : 0;
                case "borrowCount" -> {
                    check(session.permissions().contains("campus:app:use"), "no ordinary count query without permission");
                    yield 4L;
                }
                case "unreadCount" -> 2L;
                case "repairCount", "inventoryCount" -> 1L;
                case "recordRepair" -> 7L;
                case "ownCompletion" -> 1;
                default -> List.of();
            };
        });
        AppAssetServiceImpl assets = new AppAssetServiceImpl();
        inject(assets, "session", session);
        inject(assets, "query", query);
        AppAssetRecordVO asset = new AppAssetRecordVO();
        asset.assetId = 3L;
        asset.qrToken = "asset-token-123456";
        inject(assets, "assets", proxy(AppAssetMapper.class, (m, a) -> asset));
        AppProfileServiceImpl profiles = new AppProfileServiceImpl();
        inject(profiles, "session", session);
        inject(profiles, "mapper", identity);
        inject(profiles, "query", query);
        check(profiles.profile().getPersonType().equals("9"), "person type retained for display");
        check(profiles.todos().getBorrowCount() == 0, "login-only account has no borrow count");
        check(profiles.todos().getUnreadCount() == 2, "login-only account retains messages");
        reject(assets::options, "login alone does not grant business options");
        reject(() -> assets.list(new AppQueryDTO(), 99L), "login alone does not grant ordinary list");
        reject(() -> assets.detail(3L), "login alone cannot read public asset");
        profile.setPersonType("1");
        assets.list(new AppQueryDTO(), 99L);
        check(profiles.profile().getPermissions().contains("campus:app:use"),
                "student identity gets ordinary capability without business role");
        check(profiles.todos().getBorrowCount() == 4, "student identity enables borrow count");
        check(assets.options() != null, "student identity enables options");
        profile.setPersonType("3");
        check(profiles.profile().getPermissions().contains("campus:repair:execute"),
                "repairer identity gets task capability without business role");
        check(assets.scan(asset.qrToken).getAssetId().equals(3L), "assigned executor can scan task asset");
        assigned = false;
        reject(() -> assets.detail(3L), "executor cannot read unassigned public asset");
        assigned = true;
        AppRepairVO repair = new AppRepairVO();
        repair.reporterUserId = 20L;
        repair.repairerUserId = 20L;
        repair.assetId = 3L;
        repair.status = "0";
        AppRepairServiceImpl repairs = new AppRepairServiceImpl();
        inject(repairs, "session", session);
        inject(repairs, "mapper", proxy(AppRepairMapper.class, (m, a) ->
                m.equals("find") ? repair : List.of()));
        AppInventoryServiceImpl inventory = new AppInventoryServiceImpl();
        inject(inventory, "session", session);
        inject(inventory, "query", query);
        AppInventoryItemVO item = new AppInventoryItemVO();
        item.itemId = 9L;
        item.taskId = 8L;
        item.assignedUserId = 20L;
        inject(inventory, "mapper", proxy(AppInventoryMapper.class, (m, a) -> item));
        AppAttachmentServiceImpl attachments = new AppAttachmentServiceImpl();
        inject(attachments, "session", session);
        inject(attachments, "assets", assets);
        inject(attachments, "repairs", repairs);
        inject(attachments, "inventory", inventory);
        inject(attachments, "query", query);
        CampusAttachment attachment = new CampusAttachment();
        attachment.setBizType("REPAIR");
        attachment.setBizId(7L);
        inject(attachments, "appAttachmentMapper", proxy(AppAttachmentMapper.class, (m, a) ->
                switch (m) {
                    case "target" -> new AppAttachmentTargetVO(3L, 100L, 20L, "0");
                    case "detail" -> attachment;
                    case "list" -> List.of();
                    default -> throw new AssertionError("unexpected attachment write");
                }));
        check(attachments.list("REPAIR", 7L).isEmpty(), "executor reads assigned repair attachment");
        reject(() -> attachments.upload("REPAIR", 7L, null),
                "executor-reporter without ordinary permission cannot upload report photo");
        check(attachments.list("REPAIR_RECORD", 1L).isEmpty(), "executor reads assigned record attachment");
        repair.repairerUserId = 21L;
        reject(() -> attachments.list("REPAIR", 7L), "reporter attachment requires ordinary permission");
        reject(() -> attachments.url(1L), "signed URL requires current business permission");
        reject(() -> attachments.list("REPAIR_RECORD", 1L), "record attachment requires current permission");
        profile.setPersonType("9");
        reject(() -> attachments.list("ASSET", 3L), "revoked task cannot read asset attachment");
        profile.setPersonType("2");
        check(attachments.list("INVENTORY_ITEM", 9L).isEmpty(), "assigned inventory attachment readable");
        check(assets.detail(3L).getAssetId().equals(3L), "inventory executor can read assigned asset");
        published = false;
        reject(() -> attachments.list("INVENTORY_ITEM", 9L), "unpublished inventory attachment denied");
        published = true;
        item.assignedUserId = 21L;
        reject(() -> attachments.list("INVENTORY_ITEM", 9L), "foreign inventory attachment denied");
        item.assignedUserId = 20L;
        profile.setPersonType("9");
        reject(() -> attachments.list("INVENTORY_ITEM", 9L), "inventory permission revocation is immediate");
        com.cfams.profile.controller.AppProfileController profileController =
                new com.cfams.profile.controller.AppProfileController();
        inject(profileController, "session", session);
        inject(profileController, "profile", profiles);
        int[] reminderCalls = {0};
        inject(profileController, "borrows", proxy(com.cfams.borrow.service.AppBorrowService.class,
                (m, a) -> {
                    check(session.permissions().contains("campus:app:use"), "controller reminder requires ordinary permission");
                    reminderCalls[0]++;
                    return null;
                }));
        check(profileController.todos().get("data") != null && reminderCalls[0] == 0,
                "login-only todos skips borrow reminder");
        profile.setPersonType("3");
        check(profileController.todos().get("data") != null && reminderCalls[0] == 0,
                "repair-only todos skips borrow reminder");
        profile.setPersonType("1");
        profileController.todos();
        check(reminderCalls[0] == 1, "ordinary todos retains borrow reminder");
        profile.setPersonType("9");
        profileController.todos();
        check(reminderCalls[0] == 1, "changed personnel type stops reminder immediately");
        enabled = false;
        reject(profiles::profile, "disabled account cannot read profile");
        PageHelper.clearPage();
        RequestContextHolder.resetRequestAttributes();
        SecurityContextHolder.clearContext();
        System.out.println("App permission checks passed: " + checks + "; no database connection used.");
    }

    private interface Answer { Object call(String method, Object[] args); }
    private interface Action { void run() throws Exception; }
    private static <T> T proxy(Class<T> type, Answer answer) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (p, m, a) -> answer.call(m.getName(), a)));
    }
    private static void inject(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
        checks++;
    }
    private static void reject(Action action, String message) throws Exception {
        try {
            action.run();
            throw new AssertionError(message);
        } catch (ServiceException expected) {
            checks++;
        }
    }
}
