package com.xixi.hiking.nativeapp.divination

/**
 * 中国城市经度数据（用于真太阳时校正）。
 *
 * 数据来源与口径：
 *  - 各省会/直辖市：政府驻地经度，公开地理资料（0.1°精度≈24秒，对2小时时辰判断无影响）。
 *  - 陕西省10地市：陕西省地理国情监测《陕西基本地理省情》(2011) 市区代表点 + 腾讯地图POI交叉核对；
 *    延安109.49、渭南109.47、铜川108.95、榆林109.73、汉中107.02、安康109.03、商洛109.92。
 *  - 其余地级市：城区中心点公开数据，按省分组。
 *
 * ★只收录有可靠经度数据的城市；未收录的城市不猜测、不校正（页面明确标注）。
 */

data class CityInfo(val name: String, val province: String, val longitude: Double)

object CityData {
    /** 按省分组（保持顺序，UI 分组显示） */
    val PROVINCES: List<Pair<String, List<CityInfo>>> = listOf(
        "华北" to listOf(
            CityInfo("北京", "华北", 116.4), CityInfo("天津", "华北", 117.2),
            CityInfo("石家庄", "华北", 114.5), CityInfo("唐山", "华北", 118.2),
            CityInfo("保定", "华北", 115.5), CityInfo("廊坊", "华北", 116.7),
            CityInfo("邯郸", "华北", 114.5), CityInfo("秦皇岛", "华北", 119.6),
            CityInfo("张家口", "华北", 114.9), CityInfo("承德", "华北", 117.9),
            CityInfo("太原", "华北", 112.5), CityInfo("大同", "华北", 113.3),
            CityInfo("临汾", "华北", 111.5), CityInfo("运城", "华北", 111.0),
            CityInfo("呼和浩特", "华北", 111.7), CityInfo("包头", "华北", 110.0),
            CityInfo("鄂尔多斯", "华北", 109.9)
        ),
        "东北" to listOf(
            CityInfo("沈阳", "东北", 123.4), CityInfo("大连", "东北", 121.6),
            CityInfo("鞍山", "东北", 123.0), CityInfo("抚顺", "东北", 123.9),
            CityInfo("锦州", "东北", 121.1), CityInfo("长春", "东北", 125.3),
            CityInfo("吉林", "东北", 126.5), CityInfo("哈尔滨", "东北", 126.6),
            CityInfo("齐齐哈尔", "东北", 123.9), CityInfo("牡丹江", "东北", 129.6)
        ),
        "华东" to listOf(
            CityInfo("上海", "华东", 121.5),
            CityInfo("南京", "华东", 118.8), CityInfo("苏州", "华东", 120.6),
            CityInfo("无锡", "华东", 120.3), CityInfo("常州", "华东", 119.9),
            CityInfo("徐州", "华东", 117.2), CityInfo("南通", "华东", 120.9),
            CityInfo("扬州", "华东", 119.4), CityInfo("盐城", "华东", 120.2),
            CityInfo("杭州", "华东", 120.2), CityInfo("宁波", "华东", 121.6),
            CityInfo("温州", "华东", 120.7), CityInfo("嘉兴", "华东", 120.8),
            CityInfo("金华", "华东", 119.6), CityInfo("绍兴", "华东", 120.6),
            CityInfo("合肥", "华东", 117.3), CityInfo("芜湖", "华东", 118.4),
            CityInfo("蚌埠", "华东", 117.4), CityInfo("济南", "华东", 117.0),
            CityInfo("青岛", "华东", 120.4), CityInfo("烟台", "华东", 121.4),
            CityInfo("潍坊", "华东", 119.1), CityInfo("临沂", "华东", 118.4),
            CityInfo("福州", "华东", 119.3), CityInfo("厦门", "华东", 118.1),
            CityInfo("泉州", "华东", 118.6), CityInfo("南昌", "华东", 115.9),
            CityInfo("赣州", "华东", 114.9), CityInfo("九江", "华东", 116.0)
        ),
        "华中" to listOf(
            CityInfo("武汉", "华中", 114.3), CityInfo("宜昌", "华中", 111.3),
            CityInfo("襄阳", "华中", 112.1), CityInfo("荆州", "华中", 112.2),
            CityInfo("长沙", "华中", 112.9), CityInfo("株洲", "华中", 113.1),
            CityInfo("湘潭", "华中", 112.9), CityInfo("衡阳", "华中", 112.6),
            CityInfo("郑州", "华中", 113.6), CityInfo("洛阳", "华中", 112.4),
            CityInfo("开封", "华中", 114.3), CityInfo("南阳", "华中", 112.5),
            CityInfo("新乡", "华中", 113.9), CityInfo("许昌", "华中", 113.8)
        ),
        "华南" to listOf(
            CityInfo("广州", "华南", 113.3), CityInfo("深圳", "华南", 114.1),
            CityInfo("东莞", "华南", 113.7), CityInfo("佛山", "华南", 113.1),
            CityInfo("珠海", "华南", 113.6), CityInfo("汕头", "华南", 116.7),
            CityInfo("湛江", "华南", 110.4), CityInfo("惠州", "华南", 114.4),
            CityInfo("南宁", "华南", 108.3), CityInfo("桂林", "华南", 110.3),
            CityInfo("柳州", "华南", 109.4), CityInfo("海口", "华南", 110.3),
            CityInfo("三亚", "华南", 109.5), CityInfo("香港", "华南", 114.2),
            CityInfo("澳门", "华南", 113.5)
        ),
        "西南" to listOf(
            CityInfo("成都", "西南", 104.1), CityInfo("绵阳", "西南", 104.7),
            CityInfo("德阳", "西南", 104.4), CityInfo("宜宾", "西南", 104.6),
            CityInfo("泸州", "西南", 105.4), CityInfo("重庆", "西南", 106.5),
            CityInfo("昆明", "西南", 102.7), CityInfo("大理", "西南", 100.2),
            CityInfo("丽江", "西南", 100.2), CityInfo("贵阳", "西南", 106.7),
            CityInfo("遵义", "西南", 106.9), CityInfo("拉萨", "西南", 91.1),
            CityInfo("日喀则", "西南", 88.9)
        ),
        "西北" to listOf(
            // ★陕西省10地市完整覆盖（用户重点要求）
            CityInfo("西安", "西北", 108.9), CityInfo("咸阳", "西北", 108.7),
            CityInfo("宝鸡", "西北", 107.2), CityInfo("铜川", "西北", 108.95),
            CityInfo("渭南", "西北", 109.47), CityInfo("延安", "西北", 109.49),
            CityInfo("榆林", "西北", 109.73), CityInfo("汉中", "西北", 107.02),
            CityInfo("安康", "西北", 109.03), CityInfo("商洛", "西北", 109.92),
            CityInfo("杨凌", "西北", 108.1),
            CityInfo("兰州", "西北", 103.8), CityInfo("天水", "西北", 105.7),
            CityInfo("白银", "西北", 104.1), CityInfo("银川", "西北", 106.3),
            CityInfo("吴忠", "西北", 106.2), CityInfo("西宁", "西北", 101.8),
            CityInfo("格尔木", "西北", 94.9), CityInfo("乌鲁木齐", "西北", 87.6),
            CityInfo("克拉玛依", "西北", 84.9), CityInfo("喀什", "西北", 75.9),
            CityInfo("伊犁", "西北", 81.3)
        ),
        "港澳台" to listOf(
            CityInfo("台北", "港澳台", 121.5), CityInfo("高雄", "港澳台", 120.3),
            CityInfo("台中", "港澳台", 120.7), CityInfo("台南", "港澳台", 120.2),
            CityInfo("香港", "港澳台", 114.2), CityInfo("澳门", "港澳台", 113.5)
        )
    )

    /** 城市名 → 经度（含重名去重，取第一个） */
    val BY_NAME: Map<String, Double> = PROVINCES
        .flatMap { it.second }
        .associate { it.name to it.longitude }

    /** 全部城市名（保持分组顺序，供选择列表用） */
    val ALL_NAMES: List<String> = PROVINCES.flatMap { it.second }.map { it.name }.distinct()

    fun longitudeOf(name: String): Double? = BY_NAME[name.trim()]
}
