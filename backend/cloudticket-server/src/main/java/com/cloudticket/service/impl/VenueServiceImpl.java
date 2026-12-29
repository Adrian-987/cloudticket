package com.cloudticket.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.common.result.PageResult;
import com.cloudticket.mapper.ShowInfoMapper;
import com.cloudticket.mapper.VenueMapper;
import com.cloudticket.pojo.dto.AdminVenuePageQuery;
import com.cloudticket.pojo.dto.AdminVenueSaveDTO;
import com.cloudticket.pojo.entity.ShowInfo;
import com.cloudticket.pojo.entity.Venue;
import com.cloudticket.pojo.vo.IdVO;
import com.cloudticket.pojo.vo.AdminVenueVO;
import com.cloudticket.pojo.vo.VenueVO;
import com.cloudticket.service.VenueGEOService;
import com.cloudticket.service.VenueService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class VenueServiceImpl extends ServiceImpl<VenueMapper, Venue>implements VenueService {

    @Autowired
    ShowInfoMapper showInfoMapper;

    @Autowired
    VenueMapper venueMapper;

    @Autowired
    VenueGEOService venueGEOService;

    @Override
    public PageResult<VenueVO> venuePageQuery(AdminVenuePageQuery venuePageQuery) {
        Page<Venue> page=new Page<>(venuePageQuery.getPageNum(),venuePageQuery.getPageSize());
        String name = venuePageQuery.getName();
        String city=venuePageQuery.getCity();
        page=lambdaQuery()
                .like(!StrUtil.isBlank(name),Venue::getName,name)
                .eq(!StrUtil.isBlank(city),Venue::getCity,city)
                .orderByDesc(Venue::getId)
                .page(page);
        List<VenueVO> list=page.getRecords().stream().map(venue -> {
            VenueVO venueVO=new VenueVO();
            BeanUtils.copyProperties(venue,venueVO);
            return venueVO;
        }).toList();
        return PageResult.of(page.getTotal(),list);
    }

    @Override
    public IdVO venueSave(AdminVenueSaveDTO venueSaveDTO) {
        Venue one = lambdaQuery().eq(Venue::getCity, venueSaveDTO.getCity())
                .eq(Venue::getName, venueSaveDTO.getName())
                .one();
        if(one!=null){
            throw new BaseException("该城市已经存在同名场馆");
        }
        Venue venue=new Venue();
        BeanUtils.copyProperties(venueSaveDTO,venue);
        try {
            save(venue);
        } catch (DuplicateKeyException e) {
            throw new BaseException("该场馆已存在");
        }
        venueGEOService.addVenue(venue.getId(),venue.getLng(),venue.getLat());
        return new IdVO(venue.getId());
    }

    @Override
    public void venueUpdate(Long id,AdminVenueSaveDTO venueSaveDTO) {
        Long dup = lambdaQuery()
                .eq(Venue::getCity, venueSaveDTO.getCity())
                .eq(Venue::getName, venueSaveDTO.getName())
                .ne(Venue::getId, id)          // 排除自己
                .count();
        if (dup > 0){
            throw new BaseException("该城市已经存在同名场馆");
        }
        Venue venue = new Venue();
        BeanUtils.copyProperties(venueSaveDTO, venue);
        venue.setId(id);
        boolean success = false;
        try {
            success = updateById(venue);
        } catch (DuplicateKeyException e) {
            throw new BaseException("修改失败,请重新尝试");
        }
        if (!success){
            throw new BaseException("场馆不存在");
        }
        Venue venue1=getById(id);
        if (venue1!=null&&venue1.getLat()!=null&&venue1.getLng()!=null){
            venueGEOService.addVenue(id,venue1.getLng(),venue1.getLat());
        }else {
            venueGEOService.removeVenue(id);
        }
    }

    @Override
    public void venueDelete(Long id) {
        Long count = showInfoMapper.selectCount(new LambdaQueryWrapper<ShowInfo>().eq(ShowInfo::getVenueId, id));
        if(count>0){
            throw new BaseException("该场馆已被演出引用，无法删除");
        }
        boolean ok = removeById(id);
        if(!ok){
            throw new BaseException("场馆不存在");
        }
        venueGEOService.removeVenue(id);
    }

    @Override
    public AdminVenueVO venueInfo(Long id) {
        Venue venue = getById(id);
        if(venue==null){
            throw new BaseException("该场馆不存在");
        }
        AdminVenueVO venueInfoVO=new AdminVenueVO();
        BeanUtils.copyProperties(venue,venueInfoVO);
        Long count = showInfoMapper.selectCount(new LambdaQueryWrapper<ShowInfo>().eq(ShowInfo::getVenueId, id));
        venueInfoVO.setShowCount(count.intValue());
        return venueInfoVO;
    }

    @Override
    public List<VenueVO> venueList(String city) {
        List<Venue> list = venueMapper.selectList(
                new LambdaQueryWrapper<Venue>()
                        .eq(StrUtil.isNotBlank(city), Venue::getCity, city)   // 有值才拼 AND city=?
                        .orderByDesc(Venue::getId));                          // 倒序

        return list.stream().map(v -> {
            VenueVO venueVO=new VenueVO();
            BeanUtils.copyProperties(v,venueVO);
            return venueVO;
        }).toList();
    }
}
