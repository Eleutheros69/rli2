package com.example.a456

class HolidayData {

    fun getHolidayName(month: Int, day: Int, year: Int): String? {
        return when {
            month == 1 && day == 1 -> "元旦"
            month == 2 && day == 14 -> "情人节"
            month == 3 && day == 8 -> "妇女节"
            month == 3 && day == 12 -> "植树节"
            month == 4 && day == 1 -> "愚人节"
            month == 5 && day == 1 -> "劳动节"
            month == 5 && day == 4 -> "青年节"
            month == 6 && day == 1 -> "儿童节"
            month == 7 && day == 1 -> "建党节"
            month == 8 && day == 1 -> "建军节"
            month == 9 && day == 10 -> "教师节"
            month == 10 && day == 1 -> "国庆节"
            month == 12 && day == 25 -> "圣诞节"
            // 节气
            month == 2 && day in 3..5 -> "立春"
            month == 5 && day in 5..7 -> "立夏"
            month == 8 && day in 7..9 -> "立秋"
            month == 11 && day in 7..8 -> "立冬"
            else -> null
        }
    }
}