package se.hitract.service;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import se.hitract.model.*;
import se.hitract.model.enums.LANGUAGE;
import se.hitract.model.enums.PRODUCT_TYPE;
import se.hitract.service.mail.dto.ContactInfoMailDTO;
import se.hitract.service.mail.dto.MailRequestDTO;
import se.hitract.service.util.HashIdUtil;

import java.util.*;

@Service
public class MailContentBuilderService {

    @Autowired private TemplateEngine templateEngine;
    @Autowired private PropertiesService propertiesService;
    @Autowired private QrCodeService qrCodeService;

    public String build() {
        Context context = new Context();
        return templateEngine.process("mail/signup", context);
    }


    public String sendSpecialMail(String firstName) {
        Context context = new Context();
        context.setVariable("firstName", firstName);

        return templateEngine.process("mail/specialMail", context);
    }

    public String sendM1() {
        Context context = new Context();
        return templateEngine.process("mail/sendM1", context);
    }

    public String paymentReport(Date fromDate, Date toDate) {
        Context context = new Context();
        context.setVariable("fromDate", fromDate);
        context.setVariable("toDate", toDate);

        return templateEngine.process("mail/paymentReportMail", context);
    }

    public String paymentReportNoData(Date fromDate, Date toDate) {
        Context context = new Context();
        context.setVariable("fromDate", fromDate);
        context.setVariable("toDate", toDate);

        return templateEngine.process("mail/paymentReportMailNoData", context);
    }

    public String hitClubInviteMail(HitMemberDTO hitMember) {

        String data = HashIdUtil.encode(hitMember.getId());

        Context context = new Context();
        context.setVariable("data", data);
        context.setVariable("hitClub", hitMember.getHitClub());
        context.setVariable("hitMember", hitMember);
        context.setVariable("isProd", propertiesService.isProd());

        return templateEngine.process("mail/hitClubInviteMail", context);
    }

    public String studentSignInContent(MailRequestDTO request) {
        Context context = new Context();
        context.setVariable("email", request.getEmails().getFirst());
        context.setVariable("token", request.getToken());
        Object lang = request.getLanguage();
        context.setVariable("language", lang != null ? lang.toString() : "sv");
        context.setVariable("environment", propertiesService.getEnvironment());
        return templateEngine.process("mail/studentSignInMail", context);
    }

    public String studentSignUpContent(MailRequestDTO request) {
        Context context = new Context();
        context.setVariable("email", request.getEmails().getFirst());
        context.setVariable("token", request.getToken());
        context.setVariable("language", request.getLanguage());
        context.setVariable("environment", propertiesService.getEnvironment());
        return templateEngine.process("mail/studentSignUpMail", context);
    }

    public String hitClubSignInContent(MailRequestDTO request) {
        Context context = new Context();
        context.setVariable("token", request.getToken());
        context.setVariable("email", request.getEmails().getFirst());
        context.setVariable("environment", propertiesService.getEnvironment());
        return templateEngine.process("mail/hitClubSignInMail", context);
    }

    public String companySignInContent(MailRequestDTO request) {
        Context context = new Context();
        context.setVariable("token", request.getToken());
        context.setVariable("email", request.getEmails().getFirst());
        context.setVariable("newSite", request.isNewSite());
        context.setVariable("language", request.getLanguage() == null ? "sv" : request.getLanguage());
        context.setVariable("environment", propertiesService.getEnvironment());
        return templateEngine.process("mail/companySignInMail", context);
    }

    public String companySignUpContent(MailRequestDTO request) {
        Context context = new Context();
        context.setVariable("email", request.getEmails().getFirst());
        context.setVariable("environment", propertiesService.getEnvironment());
        return templateEngine.process("mail/companySignUpMail", context);
    }

    public String sendError(String msg) {
        Context context = new Context();
        context.setVariable("msg", msg);

        return templateEngine.process("mail/error", context);
    }

    public String sendWebMemberStatusChanged(MailRequestDTO request) {
        Context context = new Context();
        context.setVariable("hitMember", request.getHitMemberMailDTO());
        context.setVariable("paymentOptionId", request.getHitMemberMailDTO().getPaymentOptionId()!= null ? request.getHitMemberMailDTO().getPaymentOptionId() : null);
        context.setVariable("hitMemberIdHash",request.getHitMemberMailDTO().getHitMemberIdHash() );
        context.setVariable("isProd", propertiesService.isProd());

        return templateEngine.process("mail/webMemberStatusChanged", context);
    }

    public String sendWebOrderPayed(String hitEventName, Long entityId, boolean orderIncludesNonTickets, String hitClubName) {
        Context context = new Context();

        context.setVariable("hitEventName", hitEventName);
        context.setVariable("orderId", entityId);
        context.setVariable("orderIncludesNonTickets", orderIncludesNonTickets);
        context.setVariable("hitClubName", hitClubName);

        return templateEngine.process("mail/webOrderPayed", context);
    }

    public String sendUserProductUsed(Long userProductId) {
        Context context = new Context();
        context.setVariable("userProductUsed", userProductId);

        return templateEngine.process("mail/userProductUsed", context);
    }

    public String sendHitClubMemberPayMail(MailRequestDTO request) {
        Context context = new Context();

        context.setVariable("status", request.getHitMemberStatus());
        context.setVariable("firstName", request.getFirstName());
        context.setVariable("clubName", request.getHitClubName());
        context.setVariable("clubLogo", request.getHitClubLogo());
        context.setVariable("offerName", request.getMembershipOfferName());
        context.setVariable("activationCode", request.getActivationCode());
        context.setVariable("cancelledReason", request.getCancelledReason());
        context.setVariable("feedbackReason", request.getFeedbackReason());

        // Security & Environment
        context.setVariable("hitMemberIdHash", request.getHitMemberIdHash());
        context.setVariable("paymentOptionId", request.getPaymentOptionId());
        context.setVariable("isProd", propertiesService.isProd());

        return templateEngine.process("mail/hitClubMemberPayMail", context);
    }


    public String sendUserProductUnUsed(Long userProductId) {
        Context context = new Context();
        context.setVariable("userProduct", Map.of("userProductId", userProductId));

        return templateEngine.process("mail/userProductUnUsed", context);
    }


    public String confirmEmail(MailRequestDTO request) {
        Context context = new Context();
        context.setVariable("token", request.getToken());
        context.setVariable("environment", propertiesService.getEnvironment());
        return templateEngine.process("mail/confirmEmail", context);
    }

    public String sendOrderPayed(OrderDtoMS order) {
        Context context = new Context();
        context.setVariable("order", order);
        return templateEngine.process("mail/orderPayed", context);
    }

    public String sendPayoutReportNotMatch(MailRequestDTO request) {
        Context context = new Context();
        context.setVariable("merchantCode", request.getMerchantCode());
        context.setVariable("totalTransfer", request.getTotalTransfer());
        context.setVariable("totalTransferFee", request.getTotalTransferFee());
        context.setVariable("totalPayout", request.getTotalPayout());

        return templateEngine.process("mail/payoutReportNotMatch", context);
    }

    public String chatGroupNotSeenContent(MailRequestDTO request) {
        Context context = new Context();

		/*
    	int numberOfUnread = chatGroupRepository.countNumberOfMessagesInChatGroupSinceMessage(chatGroupParticipant.getOldestChatMessageNotClicked().getChatGroup(), chatGroupParticipant.getOldestChatMessageNotClicked());

    	context.setVariable("chatGroupParticipant", chatGroupParticipant);
    	context.setVariable("chatMessage", chatGroupParticipant.getOldestChatMessageNotClicked());
    	context.setVariable("numberOfUnread", numberOfUnread+1);

		 */
        return templateEngine.process("mail/chatGroupNotReadMail", context);
    }

    public String sendReceipt(MailRequestDTO request) {
        LANGUAGE language;
        try {
            language = LANGUAGE.valueOf(request.getLanguage());
        } catch (Exception e) {
            language = LANGUAGE.sv;
        }
        Context context = new Context();
        context.setVariable("language", language);
        return templateEngine.process("mail/sendReceipt", context);
    }

public String sendContactInfo(MailRequestDTO mailRequestDTO) {
    ContactInfoMailDTO dto = mailRequestDTO.getContactInfoMailDTO();

    Context context = new Context();
    context.setVariable("contactInfo", dto);
    context.setVariable("fromApp", dto.isFromApp());

    return templateEngine.process("mail/contactInfo", context);
}
}
