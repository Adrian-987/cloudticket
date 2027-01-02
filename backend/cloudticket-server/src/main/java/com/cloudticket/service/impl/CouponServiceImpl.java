package com.cloudticket.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import cn.hutool.core.util.DesensitizedUtil;
import com.cloudticket.common.context.BaseContext;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.common.result.PageResult;
import com.cloudticket.mapper.CouponMapper;
import com.cloudticket.mapper.UserCouponMapper;
import com.cloudticket.pojo.dto.AdminCouponSaveDTO;
import com.cloudticket.pojo.dto.AdminCouponPageQuery;
import com.cloudticket.pojo.dto.AdminCouponStatusDTO;
import com.cloudticket.pojo.vo.AdminCouponDetailVO;
import com.cloudticket.pojo.entity.Coupon;
import com.cloudticket.pojo.enums.CouponStatus;
import com.cloudticket.pojo.enums.UserCouponStatus;
import com.cloudticket.pojo.vo.AdminCouponPageVO;
import com.cloudticket.pojo.vo.AdminCouponRecordVO;
import com.cloudticket.pojo.dto.AdminCouponRecordPageQuery;
import com.cloudticket.pojo.vo.UserCouponListItemVO;

import java.util.List;
import com.cloudticket.service.CouponService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class CouponServiceImpl extends ServiceImpl<CouponMapper, Coupon>implements CouponService {

    @Autowired
    UserCouponMapper userCouponMapper;

    @Autowired
    CouponMapper couponMapper;


    @Override
    public List<UserCouponListItemVO> listItem() {
        Long userId= BaseContext.getCurrentId();
        return couponMapper.listItem(userId);
    }



    @Override
    public Long couponSave(AdminCouponSaveDTO dto) {
        validateCoupon(dto);
        Coupon coupon = new Coupon();
        BeanUtils.copyProperties(dto, coupon);
        if (!save(coupon)) {
            throw new BaseException("满减券创建失败");
        }
        return coupon.getId();
    }



    @Override
    public AdminCouponDetailVO couponDetail(Long id) {
        AdminCouponDetailVO vo = new AdminCouponDetailVO();
        BeanUtils.copyProperties(requireCoupon(id), vo);
        return vo;
    }

    @Override
    public PageResult<AdminCouponPageVO> pageCoupon(AdminCouponPageQuery query) {
        Page<AdminCouponPageVO> page=new Page<>(query.getPageNum(),query.getPageSize());
        page=couponMapper.page(page, query);
        List<AdminCouponPageVO> list=page.getRecords();
        list.forEach(vo->{
            vo.setStatusDesc(CouponStatus.of(vo.getStatus()).getDesc());
        });
        return new PageResult<>((int)page.getTotal(),list);
    }

    @Override
    public Boolean updateCoupon(Long id, AdminCouponSaveDTO dto) {
        validateCoupon(dto);
        Coupon coupon = requireCoupon(id);
        if (dto.getTotal() < coupon.getTotal() || dto.getTotal() < coupon.getIssued()) {
            throw new BaseException("发行总量只增不减，不能小于当前总量或已领取数");
        }
        // 写入时再次校验总量，只更新表单字段，避免覆盖并发领取数和启停状态。
        boolean updated = lambdaUpdate()
                .eq(Coupon::getId, id)
                .le(Coupon::getTotal, dto.getTotal())
                .le(Coupon::getIssued, dto.getTotal())
                .set(Coupon::getName, dto.getName())
                .set(Coupon::getMinAmount, dto.getMinAmount())
                .set(Coupon::getReduceAmount, dto.getReduceAmount())
                .set(Coupon::getValidStart, dto.getValidStart())
                .set(Coupon::getValidEnd, dto.getValidEnd())
                .set(Coupon::getTotal, dto.getTotal())
                .set(Coupon::getPointsCost, dto.getPointsCost())
                .update();
        if (!updated) {
            throw new BaseException("优惠券更新失败，请刷新后重试");
        }
        return Boolean.TRUE;
    }

    @Override
    public Boolean statusCoupon(Long id, AdminCouponStatusDTO dto) {
        try {
            lambdaUpdate().eq(Coupon::getId,id)
                    .set(Coupon::getStatus,dto.getStatus())
                    .update();
        } catch (Exception e) {
            throw new BaseException("启用/停用失败");
        }
        return Boolean.TRUE;
    }

    @Override
    public Boolean delectCoupon(Long id) {
        Coupon coupon = getById(id);
        if (coupon==null||coupon.getIssued()>0){
            throw new BaseException("该票已被领取,不允许删除");
        }
        try {
            removeById(id);
        } catch (Exception e) {
            throw new BaseException("删除失败,请重试");
        }
        return Boolean.TRUE;
    }

    @Override
    public PageResult<AdminCouponRecordVO> records(Long couponId, AdminCouponRecordPageQuery query) {
        int pageNum  = query.getPageNum()  == null ? 1  : query.getPageNum();
        int pageSize = query.getPageSize() == null ? 10 : Math.min(query.getPageSize(), 100);

        IPage<AdminCouponRecordVO> page = userCouponMapper.selectCouponRecords(
                new Page<>(pageNum, pageSize), couponId, query);

        page.getRecords().forEach(vo -> {
            vo.setStatusDesc(UserCouponStatus.of(vo.getStatus()).getDesc());
            String phone = vo.getPhone();
            vo.setPhone(phone != null ? DesensitizedUtil.mobilePhone(phone) : null);   // 手机号脱敏
        });
        return PageResult.of(page.getTotal(), page.getRecords());
    }

    private void validateCoupon(AdminCouponSaveDTO dto) {
        if (dto.getMinAmount().compareTo(dto.getReduceAmount()) <= 0) {
            throw new BaseException("使用门槛必须大于满减金额");
        }
        if (!dto.getValidEnd().isAfter(dto.getValidStart())) {
            throw new BaseException("有效期结束时间必须晚于开始时间");
        }
    }

    private Coupon requireCoupon(Long id) {
        Coupon coupon = getById(id);
        if (coupon == null) {
            throw new BaseException("该优惠券不存在");
        }
        return coupon;
    }
}
