package com.dailyledger.app.domain.parser

/**
 * 基于商户关键词与用户自定义规则的本地智能分类器。
 */
object CategoryClassifier {

    private val defaultKeywordToCategory: List<Pair<String, List<String>>> = listOf(
        "餐饮" to listOf(
            "美团", "饿了么", "瑞幸", "星巴克", "霸王茶姬", "喜茶", "奈雪", "蜜雪冰城",
            "麦当劳", "肯德基", "汉堡王", "海底捞", "餐厅", "饭店", "面馆", "食堂",
            "外卖", "咖啡", "奶茶", "烧烤", "火锅", "早餐", "便利店", "全家", "罗森", "7-11"
        ),
        "交通" to listOf(
            "滴滴", "高德", "花小猪", "曹操", "地铁", "公交", "高铁", "12306", "铁路",
            "航空", "机票", "中石化", "中石油", "加油", "充电", "停车", "高速", "ETC", "单车", "哈啰"
        ),
        "购物" to listOf(
            "淘宝", "天猫", "京东", "拼多多", "抖音电商", "唯品会", "得物", "山姆",
            "盒马", "永辉", "沃尔玛", "大润发", "超市", "百货", "屈臣氏", "名创优品", "苹果", "Apple"
        ),
        "居家" to listOf(
            "电费", "水费", "燃气", "物业", "房租", "宽带", "中国移动", "中国联通", "中国电信", "话费"
        ),
        "娱乐" to listOf(
            "电影", "猫眼", "淘票票", "腾讯视频", "爱奇艺", "优酷", "B站", "哔哩哔哩",
            "网易云", "QQ音乐", "Steam", "游戏", "KTV", "健身", "门票"
        ),
        "医疗" to listOf(
            "医院", "药房", "药店", "诊所", "体检", "牙科", "美团买药", "叮当快药"
        ),
        "学习" to listOf(
            "书店", "当当", "得到", "课程", "知乎", "WPS", "考试", "培训"
        )
    )

    fun inferCategoryName(
        merchant: String,
        rawText: String,
        userLearnedRules: Map<String, String> = emptyMap()
    ): String {
        val searchTarget = "$merchant $rawText".lowercase()

        // 1. 优先命中用户习惯自学习映射
        for ((keyword, categoryName) in userLearnedRules) {
            if (keyword.isNotBlank() && searchTarget.contains(keyword.lowercase())) {
                return categoryName
            }
        }

        // 2. 命中内置常见商户关键词
        for ((categoryName, keywords) in defaultKeywordToCategory) {
            if (keywords.any { searchTarget.contains(it.lowercase()) }) {
                return categoryName
            }
        }

        return "其他"
    }
}
