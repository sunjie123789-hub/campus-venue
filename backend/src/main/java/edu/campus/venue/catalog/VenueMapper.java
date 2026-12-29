package edu.campus.venue.catalog;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface VenueMapper {
    // TODO 1：在方法上使用 @Select。只查 VenueVO 的六个字段，顺序与构造器一致。
    // TODO 2：将 id 转成字符串（CAST），从 venue 按主键查询，用 #{id} 绑定参数。
    // 提示：不要使用字符串拼接。找不到时 MyBatis 会返回 null。
    @Select("SELECT CAST(id AS CHAR) AS id, name, category, capacity, enabled, revision " +
            "FROM venue WHERE id = #{id}")
    VenueVO findById(@Param("id") Long id);
// TODO 1：使用 @Select 和 <script> 编写动态 SQL
@Select("""
    <script>
        SELECT CAST(id AS CHAR) AS id,
               name, category, capacity, enabled, revision
        FROM venue
        WHERE enabled = 1

        <if test="keyword != null and keyword != ''">
            AND name LIKE CONCAT('%', #{keyword}, '%')
        </if>

        <if test="category != null and category != ''">
            AND category = #{category}
        </if>

        ORDER BY venue.id ASC
        LIMIT #{offset}, #{size}
    </script>
    """)
// TODO 2：查询 VenueVO 对应的六个字段

// TODO 3：只查询 enabled = 1 的场馆

// TODO 4：keyword 不为空时，模糊匹配 name

// TODO 5：category 不为空时，精确匹配 category

// TODO 6：按照 id 升序排列

// TODO 7：使用 LIMIT 进行分页查询

    List<VenueVO> selectPage(
            @Param("keyword") String keyword,
            @Param("category") String category,
            @Param("offset") int offset,
            @Param("size") int size
    );
    @Select("""
    <script>
        SELECT count(*)
        FROM venue
        WHERE enabled = 1
        <if test="keyword != null and keyword != ''">
            AND name LIKE CONCAT('%', #{keyword}, '%')
        </if>
        <if test="category != null and category != ''">
            AND category = #{category}
        </if>
    </script>
    """)
    long count(
            @Param("keyword") String keyword,
            @Param("category") String category
    );
}
