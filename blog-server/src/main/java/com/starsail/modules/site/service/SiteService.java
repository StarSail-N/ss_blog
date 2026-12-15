package com.starsail.modules.site.service;

import com.starsail.modules.site.entity.SiteConfig;

import java.util.Map;

/** 【Service 接口】站点内容与站点配置的读写。 */
public interface SiteService {

    /** 取某个页面的全部文案，返回 {blockKey: blockValue} */
    Map<String, String> getPage(String pageCode);

    /** 批量保存某页文案（只更新传入的 key） */
    void savePage(String pageCode, Map<String, String> blocks);

    /** 站点配置（SEO / 备案 / 功能开关），没有记录时返回默认值 */
    SiteConfig getConfig();

    /** 保存站点配置（永远只保留一行） */
    void saveConfig(SiteConfig config);
}
