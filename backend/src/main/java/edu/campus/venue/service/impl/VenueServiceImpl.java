package edu.campus.venue.service.impl;

import edu.campus.venue.service.VenueService;
import edu.campus.venue.mapper.VenueMapper;
import edu.campus.venue.vo.VenueVO;
import edu.campus.venue.common.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import edu.campus.venue.cache.VenueCache;

@Service
public class VenueServiceImpl implements VenueService {
    private final VenueMapper mapper;

    private final VenueCache cache;

    public VenueServiceImpl(VenueMapper mapper, VenueCache cache) {
        this.cache = cache;
        this.mapper = mapper;
    }

    public VenueVO detail(Long id) {
        return cache.detail(id, () -> loadEnabled(id));
    }

    private VenueVO loadEnabled(Long id) {
        VenueVO vo = mapper.findById(id);
        if (vo == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "场馆不存在");
        }
        if (!vo.enabled()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "场馆已停用");
        }
        return vo;
    }
    public PageResult<VenueVO> list(int page, int size, String keyword, String category) {
        if (page < 1 || page > 1000000 || size < 1 || size > 100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "分页参数错误");
        keyword = keyword == null ? null : keyword.trim();
        category = category == null ? null : category.trim().toUpperCase(java.util.Locale.ROOT);
        if (page == 1 && (size == 20 || size == 100)
                && (keyword == null || keyword.isEmpty()) && (category == null || category.isEmpty())) {
            return cache.firstPage(size, () -> query(1,size,null,null));
        }
        return query(page,size,keyword,category);
    }

    private PageResult<VenueVO> query(int page,int size,String keyword,String category) {
        int offset = (page - 1) * size;
        List<VenueVO> items = mapper.selectPage(keyword, category, offset, size);
        return new PageResult<>(items, mapper.count(keyword, category), page, size);
    }
}
