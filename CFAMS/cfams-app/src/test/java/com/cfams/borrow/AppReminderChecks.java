package com.cfams.borrow;

import com.cfams.asset.service.AppAssetService;
import com.cfams.borrow.domain.vo.AppBorrowVO;
import com.cfams.borrow.mapper.AppBorrowMapper;
import com.cfams.borrow.service.impl.AppBorrowServiceImpl;
import com.cfams.identity.service.AppSessionService;
import com.cfams.message.service.AppMessageService;
import com.cfams.system.service.ISysConfigService;
import java.lang.reflect.*;
import java.util.*;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;

/** 不依赖PC或数据库的提醒状态复核；数据库唯一键去重另由真实HTTP测试验证。 */
public class AppReminderChecks {
    private static int checks;
    public static void main(String[] args) throws Exception {
        AppBorrowServiceImpl service = new AppBorrowServiceImpl();
        AppBorrowVO candidate = new AppBorrowVO();candidate.borrowId=7L;candidate.assetId=3L;
        AppBorrowVO current = new AppBorrowVO();current.borrowId=7L;current.assetId=3L;
        current.applicantUserId=20L;current.status="3";current.plannedEndTime=new Date(System.currentTimeMillis()+3600000);
        List<String> operations=new ArrayList<>();Set<String> events=new LinkedHashSet<>();
        inject(service,"session",proxy(AppSessionService.class,(m,a)->20L));
        inject(service,"config",proxy(ISysConfigService.class,(m,a)->"24"));
        inject(service,"assets",proxy(AppAssetService.class,(m,a)->{operations.add("asset");return null;}));
        inject(service,"mapper",proxy(AppBorrowMapper.class,(m,a)->{
            if(m.equals("reminderCandidates"))return List.of(candidate);
            if(m.equals("selectForChange")){operations.add("borrow");return current;}
            throw new AssertionError("Unexpected reminder mapper operation "+m);
        }));
        inject(service,"messages",proxy(AppMessageService.class,(m,a)->{events.add((String)a[1]);return null;}));
        service.configureReminder(proxy(PlatformTransactionManager.class,(m,a)->{
            if(m.equals("getTransaction")){
                TransactionDefinition definition=(TransactionDefinition)a[0];
                check(definition.getIsolationLevel()==TransactionDefinition.ISOLATION_READ_COMMITTED,"Reminder must use latest committed state");
                check(definition.getPropagationBehavior()==TransactionDefinition.PROPAGATION_REQUIRES_NEW,"Reminder needs isolated transaction");
                return new SimpleTransactionStatus();
            }
            return null;
        }));
        service.remind();
        check(operations.equals(List.of("asset","borrow")),"Consistent asset then borrow lock order");
        check(events.equals(Set.of("BORROW:7:DUE_SOON")),"Preserve cross-client deduplication event key");
        current.status="5";current.actualReturnTime=new Date();current.plannedEndTime=new Date(System.currentTimeMillis()-1000);
        service.remind();check(events.size()==1,"Stale candidate must not remind after confirmed return");
        current.status="3";current.actualReturnTime=null;current.applicantUserId=21L;
        service.remind();check(events.size()==1,"Do not remind another owner");
        current.applicantUserId=20L;service.remind();check(events.contains("BORROW:7:OVERDUE"),"Preserve overdue key");
        System.out.println("App reminder checks passed: "+checks+"; no database connection used.");
    }
    private interface Answer {Object invoke(String method,Object[] args);}
    private static <T>T proxy(Class<T> type,Answer answer){return type.cast(Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(p,m,a)->answer.invoke(m.getName(),a)));}
    private static void inject(Object target,String name,Object value)throws Exception{Field field=target.getClass().getDeclaredField(name);field.setAccessible(true);field.set(target,value);}
    private static void check(boolean valid,String message){if(!valid)throw new AssertionError(message);checks++;}
}
