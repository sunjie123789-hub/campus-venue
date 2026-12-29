package edu.campus.venue.mapper;

import java.time.*;
import java.util.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AccountMapper {
    List<edu.campus.venue.entity.UserAccount> findLogin(@Param("username") String username);

    Map<String,Object> profile(@Param("userId") Long userId);

    List<String> capabilities(@Param("adminId") Long adminId);

    List<String> venueIds(@Param("adminId") Long adminId);

    List<Map<String,Object>> students();

    int addStudent(
            @Param("studentNo") String studentNo,
            @Param("fullName") String fullName,
            @Param("college") String college,
            @Param("className") String className);

    int setEnabled(@Param("enabled") boolean enabled, @Param("studentNo") String studentNo);

    List<Map<String,Object>> lockStudent(@Param("studentNo") String studentNo);

    int issueCode(
            @Param("studentNo") String studentNo,
            @Param("code") String code,
            @Param("adminId") Long adminId);

    List<Map<String,Object>> lockUnlinkedStudent(@Param("studentNo") String studentNo);

    int consumeCode(@Param("studentNo") String studentNo, @Param("code") String code);

    int addUser(@Param("username") String username, @Param("hash") String hash);

    Long lastUserId();

    int linkStudent(@Param("userId") Long userId, @Param("studentNo") String studentNo);

    int addGuard(@Param("studentId") Long studentId);
}
