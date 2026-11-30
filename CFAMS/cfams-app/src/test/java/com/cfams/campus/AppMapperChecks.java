package com.cfams.campus;

import com.cfams.asset.mapper.AppAssetMapper;
import com.cfams.borrow.domain.dto.AppBorrowQueryDTO;
import com.cfams.borrow.mapper.AppBorrowMapper;
import com.cfams.campus.config.AppExceptionAdvice;
import com.cfams.campus.domain.dto.AppQueryDTO;
import com.cfams.identity.mapper.AppIdentityMapper;
import com.cfams.inventory.mapper.AppInventoryMapper;
import com.cfams.message.domain.dto.AppMessageQueryDTO;
import com.cfams.repair.domain.dto.AppRepairQueryDTO;
import com.cfams.repair.mapper.AppRepairMapper;
import java.nio.file.*;
import java.io.InputStream;
import java.util.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** 独立App类路径验证：不加载PC模块，解析所有App查询并核验锁/身份条件。 */
public class AppMapperChecks {
    private static int checks;
    public static void main(String[] args) throws Exception {
        Configuration c = new Configuration();
        c.setMapUnderscoreToCamelCase(true);
        try (java.util.stream.Stream<Path> files = Files.walk(Paths.get("cfams-app/src/main/resources/mapper/app"))) {
            for (Path path : files.filter(p -> p.toString().endsWith(".xml")).toList()) {
                try (InputStream in = Files.newInputStream(path)) {
                    new XMLMapperBuilder(in, c, path.toString(), c.getSqlFragments()).parse();
                }
            }
        }
        c.addMapper(AppIdentityMapper.class);
        c.addMapper(AppInventoryMapper.class);
        // 强制解析所有延迟引用，防止XML本身可parse但启动时才发现缺失resultMap。
        for (String name : new ArrayList<>(c.getMappedStatementNames())) {
            if (name.contains(".")) check(c.hasStatement(name), "Unresolved statement: " + name);
        }
        AppBorrowQueryDTO borrow = new AppBorrowQueryDTO();
        borrow.setSelfUserId(20L);
        borrow.setKeyword("设备");
        borrow.setStatus("3");
        borrow.setBorrowId(8L);
        for (String method : List.of("list", "reminderCandidates", "handovers")) {
            String sql = c.getMappedStatement(AppBorrowMapper.class.getName()+"."+method).getBoundSql(borrow).getSql();
            check(sql.contains("b.applicant_user_id="), "Borrow query must be owner scoped");
        }
        AppRepairQueryDTO repair = new AppRepairQueryDTO();
        repair.setSelfUserId(20L);
        repair.setRepairerUserId(20L);
        repair.setKeyword("投影");
        repair.setStatus("2");
        String repairSql=c.getMappedStatement(AppRepairMapper.class.getName()+".list").getBoundSql(repair).getSql();
        check(repairSql.contains("r.repairer_user_id="), "Repair assigned query missing");
        AppQueryDTO q = new AppQueryDTO();
        q.setKeyword("设备"); q.setTaskId(1L);q.setStatus("1");
        for(String method:List.of("assets","tasks")) {
            check(!c.getMappedStatement("com.cfams.campus.mapper.AppQueryMapper."+method)
                    .getBoundSql(Map.of("q",q,"userId",20L)).getSql().isBlank(),"App list SQL missing");
        }
        for (String method : List.of("assets", "visible")) {
            String sql = c.getMappedStatement("com.cfams.campus.mapper.AppQueryMapper." + method)
                    .getBoundSql(Map.of("q", q, "userId", 20L, "assetId", 3L)).getSql();
            Object parsed = Class.forName("net.sf.jsqlparser.parser.CCJSqlParserUtil")
                    .getMethod("parse", String.class).invoke(null, sql);
            check(parsed != null, "Asset visibility SQL must parse");
            check(sql.contains("m.perms='campus:app:use'"), "Ordinary asset scope requires role grant");
            check(sql.contains("r.repairer_user_id=") && sql.contains("m.perms='campus:repair:execute'"),
                    "Repair asset scope requires permission and assignment");
            check(sql.contains("i.assigned_user_id=") && sql.contains("m.perms='campus:inventory:execute'")
                    && sql.contains("t.publish_time IS NOT NULL"),
                    "Inventory asset scope requires permission, assignment and published task");
        }
        AppMessageQueryDTO message=new AppMessageQueryDTO();message.setKeyword("借用");message.setStatus("0");
        check(c.getMappedStatement("com.cfams.message.mapper.AppMessageMapper.list")
                .getBoundSql(Map.of("q",message,"userId",20L)).getSql().contains("read_flag"),"Message column changed");
        for(String statement:List.of(AppAssetMapper.class.getName()+".selectAssetForChange",
                AppBorrowMapper.class.getName()+".selectForChange",AppRepairMapper.class.getName()+".selectForChange",
                AppInventoryMapper.class.getName()+".selectTaskForChange",AppInventoryMapper.class.getName()+".selectItemForChange")) {
            org.apache.ibatis.mapping.MappedStatement ms=c.getMappedStatement(statement);
            check(ms.getBoundSql(1L).getSql().toUpperCase(Locale.ROOT).contains("FOR UPDATE"),"Missing App row lock");
            check(ms.isFlushCacheRequired()&&!ms.isUseCache(),"Row lock query must bypass cached state");
        }
        check(c.getMappedStatement(AppBorrowMapper.class.getName()+".requestReturn").getBoundSql(Map.of("id",1L,"userId",20L,"actor","test")).getSql().contains("status='3'"),"Return state guard missing");
        for(Class<?> type:AppExceptionAdvice.class.getAnnotation(RestControllerAdvice.class).assignableTypes()) {
            check(type.getSimpleName().startsWith("App"),"App exception advice targets PC");
        }
        check(!Files.readString(Paths.get("cfams-app/pom.xml")).contains("<artifactId>cfams-pc</artifactId>"),"App depends on PC");
        try { Class.forName("com.cfams.borrow.service.CampusBorrowService");throw new AssertionError("Run this check without PC classes"); }
        catch(ClassNotFoundException expected) { checks++; }
        for(String forbidden:List.of("audit","confirm","assign","verify","review","changeState","updateAsset")) {
            for(Class<?> mapper:List.of(AppBorrowMapper.class,AppRepairMapper.class,AppInventoryMapper.class,AppAssetMapper.class)) {
                check(Arrays.stream(mapper.getMethods()).noneMatch(m->m.getName().equals(forbidden)),"App must not copy PC admin mutation");
            }
        }
        System.out.println("App mapper checks passed: "+checks+"; PC module absent; no database connection used.");
    }
    private static void check(boolean valid,String message){if(!valid)throw new AssertionError(message);checks++;}
}
