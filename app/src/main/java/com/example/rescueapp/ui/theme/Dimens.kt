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
    val buttonHeight = 48.dp
    val bigButtonHeight = 56.dp
    val iconSmall = 18.dp
    val iconMedium = 24.dp
    val starSize = 40.dp
    val normalBorder = 1.dp
    val selectedBorder = 2.dp
    val descriptionMinHeight = 120.dp
    /** Chừa chỗ cuối danh sách để nút nổi (FAB) không che mục cuối. */
    val fabClearance = 96.dp
    val barHeight = 10.dp
    val barLabelWidth = 112.dp
    val statCardMinWidth = 150.dp
    val progressSize = 20.dp
    val progressStroke = 2.dp
    val chipIcon = 16.dp
    val chipPaddingHorizontal = 10.dp
    val chipPaddingVertical = 5.dp
    /** Chấm trạng thái ở dòng thời gian. */
    val timelineDot = 12.dp
    val timelineLine = 2.dp
    val timelineDash = 6.dp
    val timelineGap = 4.dp
    /** Khối "mặt đường": vạch kẻ đường xiên bên phải và vạch tiến trình ngang. */
    val laneWidth = 9.dp
    val laneDash = 26.dp
    val laneGap = 20.dp
    val laneInset = 36.dp
    /** Vạch ở trang chủ dừng phía trên hai nút. */
    val homeLaneLength = 100.dp
    val progressDash = 7.dp
    val progressRadius = 2.dp
    /** Hàng chọn dạng viên (tab con, loại xe). */
    val segmentHeight = 48.dp
    val segmentInset = 4.dp
    val segmentRadius = 11.dp
    /** Vòng tròn nền của biểu tượng ở trạng thái rỗng / lỗi và ảnh đại diện. */
    val iconBadge = 72.dp
    val avatar = 52.dp
    /** Khung xám (skeleton) khi danh sách đang tải lần đầu. */
    val skeletonItemHeight = 88.dp
    val skeletonLineHeight = 14.dp
    val bubbleMaxWidth = 320.dp
    val bubbleRadius = 18.dp
    val bubbleTail = 4.dp
    val typingDot = 8.dp
    val typingJump = 4.dp
}
