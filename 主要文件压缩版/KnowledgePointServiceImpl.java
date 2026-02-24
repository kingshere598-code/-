package com.examwall.backend.service.impl;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.examwall.backend.entity.KnowledgePoint;
import com.examwall.backend.mapper.KnowledgePointMapper;
import com.examwall.backend.service.KnowledgePointService;
import org.springframework.stereotype.Service;

@Service
public class KnowledgePointServiceImpl extends ServiceImpl<KnowledgePointMapper, KnowledgePoint> implements KnowledgePointService {}