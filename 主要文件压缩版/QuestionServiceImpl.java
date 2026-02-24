package com.examwall.backend.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.examwall.backend.entity.Question;
import com.examwall.backend.mapper.QuestionMapper;
import com.examwall.backend.service.QuestionService;
import org.springframework.stereotype.Service;

@Service
public class QuestionServiceImpl extends ServiceImpl<QuestionMapper, Question> implements QuestionService {
}