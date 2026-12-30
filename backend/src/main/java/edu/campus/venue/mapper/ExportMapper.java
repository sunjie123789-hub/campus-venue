package edu.campus.venue.mapper;

import edu.campus.venue.vo.ExportRow;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.cursor.Cursor;

@Mapper
public interface ExportMapper {
    List<Long> authorizedVenues(@Param("userId") long userId, @Param("venueId") Long venueId);

    Cursor<ExportRow> orders(@Param("userId") long userId, @Param("venueId") Long venueId,
                             @Param("day") LocalDate day, @Param("until") LocalDate until,
                             @Param("status") String status);

    void record(@Param("userId") long userId, @Param("venueId") long venueId,
                @Param("trace") String trace);
}
