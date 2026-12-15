package com.starsail.modules.theme.service;

import com.starsail.modules.theme.vo.ThemeConfigVO;

/** 【Service 接口】主题配置读写。 */
public interface ThemeService {
    ThemeConfigVO getConfig();
    void save(ThemeConfigVO vo);
}
