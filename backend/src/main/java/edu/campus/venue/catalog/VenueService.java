package edu.campus.venue.catalog;

import edu.campus.venue.common.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class VenueService {
    private final VenueMapper mapper;

    public VenueService(VenueMapper mapper) {
        this.mapper = mapper;
    }

    public VenueVO detail(Long id) {
        // TODO 3：调用 mapper.findById(id)。
        VenueVO vo = mapper.findById(id);
        // TODO 4：依次判断查不到、已停用。两种情况均抛出 404，避免暴露隐藏资源。
        if (vo == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "场馆不存在");
        }
        if (!vo.enabled()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "场馆已停用");
        }
        // TODO 5：正常时直接返回该对象，删除下方占位异常。
        return vo;
    }
    public PageResult<VenueVO> list(
            int page,
            int size,
            String keyword,
            String category
    ) {
        // TODO 1：校验 page 和 size

        // TODO 2：计算 offset

        // TODO 3：调用 mapper.selectPage()，用 List<VenueVO> 接收

        // TODO 4：调用 mapper.count()，用 long 接收

        // TODO 5：使用 new PageResult<>() 封装以上数据并返回
    }
}
