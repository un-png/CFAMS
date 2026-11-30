package com.cfams.identity;

import com.cfams.common.annotation.Excel;
import com.cfams.identity.domain.dto.PersonSaveDTO;
import com.cfams.identity.service.impl.CampusIdentityServiceImpl;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/** 离线检查人员类型校验、Excel中文转换和模板字典，不连接数据库。 */
public class PersonTypeChecks {
    /** 验证三种合法人员类型及非法值，复用真实导入解析方法检查中文和编码输入。 */
    public static void main(String[] args) throws Exception {
        int checks = 0;
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
             XSSFWorkbook workbook = new XSSFWorkbook()) {
            Validator validator = factory.getValidator();
            PersonSaveDTO dto = new PersonSaveDTO();
            for (String type : new String[] {"1", "2", "3"}) {
                dto.setPersonType(type);
                require(validator.validateProperty(dto, "personType").isEmpty(), "合法类型被拒绝：" + type);
                checks++;
            }
            for (String type : new String[] {"0", "4", "13", "", "维修人员"}) {
                dto.setPersonType(type);
                require(!validator.validateProperty(dto, "personType").isEmpty(), "非法接口类型未被拒绝：" + type);
                checks++;
            }
            Method readRow = CampusIdentityServiceImpl.class.getDeclaredMethod(
                    "readRow", Row.class, Map.class, DataFormatter.class);
            readRow.setAccessible(true);
            Map<String, Integer> columns = new HashMap<>();
            columns.put("学号或工号", 0);
            columns.put("人员类型", 1);
            columns.put("姓名", 2);
            columns.put("部门ID", 3);
            Row row = workbook.createSheet().createRow(1);
            row.createCell(0).setCellValue("REPAIR-DEMO");
            row.createCell(2).setCellValue("维修人员测试");
            row.createCell(3).setCellValue(103);
            CampusIdentityServiceImpl service = new CampusIdentityServiceImpl();
            String[][] examples = {{"学生", "1"}, {"教职工", "2"}, {"维修人员", "3"}, {"3", "3"}};
            for (String[] example : examples) {
                row.createCell(1).setCellValue(example[0]);
                PersonSaveDTO parsed = (PersonSaveDTO) readRow.invoke(service, row, columns, new DataFormatter());
                require(example[1].equals(parsed.getPersonType()), "Excel人员类型转换错误");
                require(validator.validate(parsed).isEmpty(), "有效导入行校验失败");
                checks += 2;
            }
            Excel annotation = PersonSaveDTO.class.getDeclaredField("personType").getAnnotation(Excel.class);
            require("1=学生,2=教职工,3=维修人员".equals(annotation.readConverterExp()), "模板缺少维修人员");
            checks++;
        }
        System.out.println("Person type checks passed: " + checks + "; no database writes.");
    }

    /** 不符合预期时中止检查并报告具体原因。 */
    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
