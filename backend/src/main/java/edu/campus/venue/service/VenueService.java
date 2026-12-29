package edu.campus.venue.service;

import edu.campus.venue.vo.VenueVO;
import edu.campus.venue.common.PageResult;

public interface VenueService {
    VenueVO detail(Long id);
    PageResult<VenueVO> list(int page, int size, String keyword, String category);
}
