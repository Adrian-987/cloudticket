package com.cloudticket.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cloudticket.pojo.entity.LocalMessage;

public interface LocalMessageService extends IService<LocalMessage> {
    public void doSend(LocalMessage message);
    public void sendMessage(String bizNo,String topiTag,Object payload);
}
