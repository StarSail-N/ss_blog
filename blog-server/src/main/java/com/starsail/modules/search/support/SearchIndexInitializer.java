package com.starsail.modules.search.support;

import com.starsail.modules.search.service.ArticleSearchService;
import com.starsail.modules.search.vo.SearchStatusVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 启动时保证索引可用。
 *
 * 为什么需要它：ES 是"额外依赖"，删了索引、换了机器、重建了数据库，
 * 都会出现「文章在库里、搜索搜不到」的诡异状态。让应用启动时自己对齐一次，
 * 比在文档里写一句"记得手动重建"靠谱得多。
 *
 * 策略：
 * - ES 不可达 → 只打一行 warn，不影响启动（搜索自动降级为数据库 LIKE）
 * - 索引不存在或为空 → 自动全量灌一次
 * - 已有数据 → 什么都不做（避免每次重启都全量重建）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SearchIndexInitializer implements ApplicationRunner {

    private final ArticleSearchService searchService;

    @Override
    public void run(ApplicationArguments args) {
        try {
            SearchStatusVO st = searchService.status();
            if (!st.isHealthy()) {
                log.warn("搜索索引未就绪：{}（全站搜索将使用数据库 LIKE 兜底）", st.getMessage());
                return;
            }
            if (st.getDocCount() == 0) {
                log.info("索引 {} 为空，开始自动灌入数据库中的已发布文章…", st.getIndexName());
                long n = searchService.rebuildAll();
                log.info("自动建索引完成，共 {} 篇", n);
            } else {
                log.info("搜索索引就绪：{}（{} 篇文档）", st.getIndexName(), st.getDocCount());
            }
        } catch (Exception e) {
            // 搜索是可选能力，它的初始化失败不该拖垮整个应用
            log.warn("搜索索引初始化失败，已跳过（搜索将走数据库兜底）：{}", e.getMessage());
        }
    }
}
