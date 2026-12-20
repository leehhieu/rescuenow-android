package com.example.rescueapp.ui.theme

import androidx.compose.ui.unit.dp

/** Khoảng cách, kích thước dùng chung — Composable lấy từ đây, không viết số dp trực tiếp. */
object Dimens {
    val spaceXs = 4.dp
    val spaceS = 8.dp
    val spaceM = 12.dp
    val spaceL = 16.dp
    val spaceXl = 24.dp
    val spaceXxl = 32.dp

    /** Độ rộng tối đa của form trên máy tính bảng / xoay ngang (form không giãn hết màn hình). */
    val formMaxWidth = 560.dp
    val iconLarge = 48.dp
    val bigButtonHeight = 72.dp
    val starSize = 40.dp
    val normalBorder = 1.dp
    val selectedBorder = 2.dp
    val descriptionMinHeight = 120.dp
    /** Chừa chỗ cuối danh sách để nút nổi (FAB) không che mục cuối. */
    val fabClearance = 96.dp
    val barHeight = 12.dp
    val barLabelWidth = 120.dp
    val statCardMinWidth = 150.dp
    val progressSize = 20.dp
    val progressStroke = 2.dp
    val chipIcon = 16.dp
    val chipPaddingVertical = 6.dp
    /** Chấm trạng thái ở dòng thời gian. */
    val timelineDot = 12.dp
    val timelineLine = 2.dp
    /** Vạch màu trạng thái bên trái thẻ danh sách. */
    val accentBar = 6.dp
    /** Khung xám (skeleton) khi danh sách đang tải lần đầu. */
    val skeletonItemHeight = 88.dp
    val skeletonLineHeight = 14.dp
    val bubbleMaxWidth = 320.dp
    val bubbleRadius = 16.dp
    val bubbleTail = 4.dp
    val typingDot = 8.dp
    val typingJump = 4.dp
}
