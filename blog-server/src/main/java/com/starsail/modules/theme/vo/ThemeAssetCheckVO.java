package com.starsail.modules.theme.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 【VO】背景素材体检结果。
 *
 * 后台"检测素材"按钮与启动自检共用：
 * total = 配置里引用的素材数；ok = 可读有效；restored = 本次从备份自动恢复的；
 * lost = 主文件与备份都丢失（只能重新上传）。
 */
@Data
public class ThemeAssetCheckVO {

    private int total;
    /** 可用数量（含本次自动恢复的） */
    private int ok;
    /** 本次从备份恢复的数量 */
    private int restored;
    /** 本次补齐备份的数量（主文件在、备份缺） */
    private int backedUp;
    /** 丢失且无备份的数量 */
    private int lost;
    /** 一句话结论，直接展示在后台 */
    private String summary;
    private List<Item> items = new ArrayList<>();

    @Data
    public static class Item {
        private String url;
        /** 相对路径（theme/... 或旧数据的 wallpaper/...） */
        private String file;
        /** 备份相对路径 */
        private String backup;
        private boolean exists;
        private boolean readable;
        private boolean backupExists;
        /** 本次从备份恢复了主文件 */
        private boolean restored;
        /** 本次把主文件补进了备份 */
        private boolean backedUp;
        private boolean valid;
        private boolean lost;
        private long size;
        /** 外链（http/https）不参与本地校验 */
        private boolean external;
        /** 不正常时的原因；正常为 null */
        private String reason;
    }
}
