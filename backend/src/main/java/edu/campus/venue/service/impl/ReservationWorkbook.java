package edu.campus.venue.service.impl;

import edu.campus.venue.vo.ExportRow;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.zip.*;
import static edu.campus.venue.common.Api.require;

/** 单表 OOXML。所有单元格都写成内联文本，保留长编号、前导零和公式样式的原始输入。 */
final class ReservationWorkbook {
    static final Map<String,String> STATUS = Map.of("PENDING","待审核","APPROVED","审核通过",
            "REJECTED","审核驳回","CANCELLED","已取消");
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    private static final String NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    private static final String TYPES = """
        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
          <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
          <Default Extension="xml" ContentType="application/xml"/>
          <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
          <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
        </Types>""";

    private static void part(ZipOutputStream zip, String path, String xml) throws IOException {
        zip.putNextEntry(new ZipEntry(path));
        zip.write(xml.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String link(String type, String target) {
        return """
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="%s/%s" Target="%s"/>
            </Relationships>""".formatted(REL,type,target);
    }

    private static void row(Writer writer, int number, String... cells) throws IOException {
        writer.write("<row r='"+number+"'>");
        for (int i=0; i<cells.length; i++) {
            String value=Objects.toString(cells[i],"").replaceAll("[\\p{Cntrl}&&[^\\t\\n\\r]]","")
                    .replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
            writer.write("<c r='"+(char)('A'+i)+number+"' t='inlineStr'><is><t xml:space='preserve'>");
            writer.write(value);
            writer.write("</t></is></c>");
        }
        writer.write("</row>");
    }

    static byte[] write(Iterable<ExportRow> orders) throws IOException {
        var bytes=new ByteArrayOutputStream();
        try (var zip=new ZipOutputStream(bytes)) {
            part(zip,"[Content_Types].xml",TYPES);
            part(zip,"_rels/.rels",link("officeDocument","xl/workbook.xml"));
            part(zip,"xl/_rels/workbook.xml.rels",link("worksheet","worksheets/sheet1.xml"));
            part(zip,"xl/workbook.xml","""
                <workbook xmlns="%s" xmlns:r="%s"><sheets>
                  <sheet name="预约记录" sheetId="1" r:id="rId1"/>
                </sheets></workbook>""".formatted(NS,REL));
            zip.putNextEntry(new ZipEntry("xl/worksheets/sheet1.xml"));
            var writer=new BufferedWriter(new OutputStreamWriter(zip,StandardCharsets.UTF_8));
            writer.write("""
                <worksheet xmlns="%s">
                <sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>
                <cols><col min="1" max="3" width="24" customWidth="1"/>
                <col min="4" max="7" width="17" customWidth="1"/>
                <col min="8" max="8" width="24" customWidth="1"/>
                <col min="9" max="9" width="50" customWidth="1"/></cols><sheetData>
                """.formatted(NS));
            int n=1;
            row(writer,n,"订单号","学生账号","场馆","资源","预约日期","时段","状态","提交时间","驳回原因");
            for (ExportRow order:orders) {
                require(n<1048576,400,"超过单张工作表上限，请缩小日期范围");
                var start=order.startsAt();
                row(writer,++n,Long.toString(order.id()),order.username(),order.venueName(),order.resourceCode(),
                        start.toLocalDate().toString(),CLOCK.format(start)+"–"+CLOCK.format(start.plusHours(1)),
                        STATUS.getOrDefault(order.status(),order.status()),STAMP.format(order.createdAt()),order.rejectReason());
            }
            writer.write("</sheetData><autoFilter ref='A1:I"+n+"'/></worksheet>");
            writer.flush();
            zip.closeEntry();
        }
        return bytes.toByteArray();
    }
}
