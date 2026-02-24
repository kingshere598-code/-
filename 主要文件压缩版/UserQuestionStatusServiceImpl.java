package com.examwall.backend.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.examwall.backend.entity.UserQuestionStatus;
import com.examwall.backend.mapper.UserQuestionStatusMapper;
import com.examwall.backend.service.UserQuestionStatusService;
import org.springframework.stereotype.Service;

@Service
public class UserQuestionStatusServiceImpl extends ServiceImpl<UserQuestionStatusMapper, UserQuestionStatus> implements UserQuestionStatusService {
}