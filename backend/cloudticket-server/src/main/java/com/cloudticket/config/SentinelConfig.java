package com.cloudticket.config;

import com.alibaba.csp.sentinel.annotation.aspectj.SentinelResourceAspect;
import com.alibaba.csp.sentinel.slots.block.RuleConstant;
import com.alibaba.csp.sentinel.slots.block.degrade.DegradeRule;
import com.alibaba.csp.sentinel.slots.block.degrade.DegradeRuleManager;
import com.alibaba.csp.sentinel.slots.block.degrade.circuitbreaker.CircuitBreakerStrategy;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRule;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRuleManager;
import com.alibaba.csp.sentinel.slots.block.flow.param.ParamFlowRule;
import com.alibaba.csp.sentinel.slots.block.flow.param.ParamFlowRuleManager;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class SentinelConfig {

    @Bean
    public SentinelResourceAspect sentinelResourceAspect() {
        return new SentinelResourceAspect();
    }

    @PostConstruct
    public void initRules(){
        FlowRule flowRule=new FlowRule("/user/orders");
        flowRule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        flowRule.setCount(30);
        flowRule.setControlBehavior(RuleConstant.CONTROL_BEHAVIOR_DEFAULT);
        FlowRuleManager.loadRules(List.of(flowRule));

        ParamFlowRule stockHot = new ParamFlowRule("sessionStock");
        stockHot.setParamIdx(0);
        stockHot.setGrade(RuleConstant.FLOW_GRADE_QPS);
        stockHot.setCount(10);
        stockHot.setDurationInSec(1);
        ParamFlowRuleManager.loadRules(List.of(stockHot));

        DegradeRule refundDegrade = new DegradeRule("alipayRefund");
        refundDegrade.setGrade(CircuitBreakerStrategy.SLOW_REQUEST_RATIO.getType());
        refundDegrade.setCount(3000);
        refundDegrade.setSlowRatioThreshold(0.5);
        refundDegrade.setMinRequestAmount(5);
        refundDegrade.setStatIntervalMs(10000);
        refundDegrade.setTimeWindow(30);
        DegradeRuleManager.loadRules(List.of(refundDegrade));
    }
}
