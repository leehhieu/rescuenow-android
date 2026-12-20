package com.example.rescueapp.testing

import com.example.rescueapp.core.model.AiSource
import com.example.rescueapp.core.model.IncidentCategory
import com.example.rescueapp.core.model.RequestStatus
import com.example.rescueapp.core.model.ServiceCode
import com.example.rescueapp.core.model.Urgency
import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.network.dto.request.AssistantAction
import com.example.rescueapp.core.network.dto.request.ChatRequest
import com.example.rescueapp.core.network.dto.request.ChatResponse
import com.example.rescueapp.core.network.dto.request.ClassificationDto
import com.example.rescueapp.core.network.dto.request.SourceDto
import com.example.rescueapp.core.network.dto.request.SuggestionDto
import com.example.rescueapp.core.network.dto.request.CompanyInfoDto
import com.example.rescueapp.core.network.dto.request.CreateRescueRequest
import com.example.rescueapp.core.network.dto.request.MatchDto
import com.example.rescueapp.core.network.dto.request.MatchRequest
import com.example.rescueapp.core.network.dto.request.RequestDetailDto
import com.example.rescueapp.core.network.dto.request.RequestSummaryDto
import com.example.rescueapp.core.network.dto.request.ReviewDto
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.data.repository.RequestRepository

fun classification(
    category: IncidentCategory = IncidentCategory.TIRE,
    urgency: Urgency = Urgency.MEDIUM,
    confidence: Double = 0.9,
    lowConfidence: Boolean = false,
    source: AiSource = AiSource.LLM,
    services: List<ServiceCode> = listOf(ServiceCode.TIRE_REPAIR, ServiceCode.TIRE_REPLACE),
) = ClassificationDto(101, category, urgency, services, confidence, lowConfidence, "Thủng lốp", source)

fun match(id: Long, price: Long = 64_000) = MatchDto(
    companyId = id, companyName = "Cứu hộ $id", companyPhone = "0981000003", distanceKm = 3.7, etaMinutes = 14,
    estimatedPrice = price, ratingAvg = 4.6, ratingCount = 12, score = 0.8, reasons = listOf("Gần nhất (3,7 km)"),
)

fun detail(
    id: Long = 55,
    status: RequestStatus = RequestStatus.PENDING,
    canCancel: Boolean = status == RequestStatus.PENDING,
    canReview: Boolean = false,
) = RequestDetailDto(
    id = id, status = status, createdAt = "2026-12-01T03:00:00Z", updatedAt = "2026-12-01T03:00:00Z",
    vehicleType = VehicleType.MOTORBIKE, description = "Xe máy bị thủng lốp trước cổng trường",
    addressText = "ĐH Bách khoa Hà Nội, Q. Hai Bà Trưng", lat = 21.0050, lng = 105.8430,
    category = IncidentCategory.TIRE, urgency = Urgency.MEDIUM, serviceCode = ServiceCode.TIRE_REPAIR,
    company = CompanyInfoDto(3, "Cứu hộ Thanh Xuân", "0981000003", "235 Nguyễn Trãi"),
    distanceKm = 3.7, etaMinutes = 14, estimatedPrice = 64_000, canCancel = canCancel, canReview = canReview,
)

/** Lời đáp của trợ lý: mặc định thủng lốp, tin cậy, kèm một thẻ công ty. */
fun chatResponse(
    reply: String = "1. Dắt xe vào lề.",
    source: AiSource = AiSource.LLM,
    actions: List<AssistantAction> = listOf(AssistantAction.SHOW_COMPANIES),
    lowConfidence: Boolean = false,
    urgency: Urgency = Urgency.MEDIUM,
    companies: List<MatchDto> = listOf(match(3)),
    classificationId: Long? = 201,
) = ChatResponse(
    reply = reply, source = source, emergency = AssistantAction.CALL_EMERGENCY in actions, actions = actions,
    suggestion = SuggestionDto(IncidentCategory.TIRE, urgency, ServiceCode.TIRE_REPAIR, VehicleType.MOTORBIKE,
        if (lowConfidence) 0.4 else 0.9, lowConfidence),
    companies = companies, sources = listOf(SourceDto("tire-flat-motorbike", "Xe máy thủng lốp", "Nguồn")),
    classificationId = classificationId,
)

/** Repository giả cho các màn người dùng: ghi lại lời gọi, trả kết quả cho trước (detail theo hàng đợi). */
class FakeRequestRepository : RequestRepository {
    var classifyResult: AppResult<ClassificationDto> = AppResult.Success(classification())
    val chatResults = ArrayDeque<AppResult<ChatResponse>>()
    val chatCalls = mutableListOf<ChatRequest>()
    var searchResult: AppResult<List<MatchDto>> = AppResult.Success(listOf(match(3), match(1, 73_000)))
    var createResult: AppResult<RequestDetailDto> = AppResult.Success(detail())
    var activeResult: AppResult<RequestDetailDto?> = AppResult.Success(null)
    var mineResult: AppResult<List<RequestSummaryDto>> = AppResult.Success(emptyList())
    var cancelResult: AppResult<RequestDetailDto> = AppResult.Success(detail(status = RequestStatus.CANCELLED))
    var reviewResult: AppResult<ReviewDto> = AppResult.Success(ReviewDto(9, 5, null, "2026-12-01T05:00:00Z"))
    /** Mỗi lần gọi detail lấy phần tử đầu; còn một phần tử thì lặp lại phần tử đó. */
    val detailResults = ArrayDeque<AppResult<RequestDetailDto>>()

    val classifyCalls = mutableListOf<Pair<String, VehicleType>>()
    val searchCalls = mutableListOf<MatchRequest>()
    val createCalls = mutableListOf<CreateRescueRequest>()
    val reviewCalls = mutableListOf<Triple<Long, Int, String?>>()
    var detailCalls = 0
    var mineCalls = 0

    override suspend fun classify(description: String, vehicleType: VehicleType): AppResult<ClassificationDto> {
        classifyCalls += description to vehicleType
        return classifyResult
    }

    /** Lấy lần lượt từ [chatResults]; hàng đợi rỗng thì trả [chatResponse] mặc định. */
    override suspend fun chat(request: ChatRequest): AppResult<ChatResponse> {
        chatCalls += request
        return chatResults.removeFirstOrNull() ?: AppResult.Success(chatResponse())
    }

    override suspend fun search(query: MatchRequest): AppResult<List<MatchDto>> {
        searchCalls += query
        return searchResult
    }

    override suspend fun create(request: CreateRescueRequest): AppResult<RequestDetailDto> {
        createCalls += request
        return createResult
    }

    override suspend fun active() = activeResult

    override suspend fun mine(): AppResult<List<RequestSummaryDto>> {
        mineCalls++
        return mineResult
    }

    override suspend fun detail(id: Long): AppResult<RequestDetailDto> {
        detailCalls++
        return if (detailResults.size > 1) detailResults.removeFirst() else detailResults.first()
    }

    override suspend fun cancel(id: Long, reason: String?) = cancelResult

    override suspend fun review(id: Long, rating: Int, comment: String?): AppResult<ReviewDto> {
        reviewCalls += Triple(id, rating, comment)
        return reviewResult
    }
}
