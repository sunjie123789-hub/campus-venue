package edu.campus.venue.mapper;

import edu.campus.venue.vo.VenueVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;


import java.util.List;

@Mapper
public interface VenueMapper {

    VenueVO findById(@Param("id") Long id);

    List<VenueVO> selectPage(
            @Param("keyword") String keyword,
            @Param("category") String category,
            @Param("offset") int offset,
            @Param("size") int size
    );

    long count(
            @Param("keyword") String keyword,
            @Param("category") String category
    );
}
