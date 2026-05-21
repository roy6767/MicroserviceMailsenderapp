package se.hitract.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import se.hitract.model.*;
import se.hitract.model.domains.MAIL_TYPE;
import se.hitract.model.enums.EntityType;
import se.hitract.repository.SentMailRepository;
import se.hitract.service.mail.dto.ContactInfoMailDTO;
import se.hitract.service.mail.dto.MailRequestDTO;

@Slf4j
@Service
@RequiredArgsConstructor
public class MailSenderService {

    private final MailgunHttpService mailgunHttpService;
    private final MailContentBuilderService mailContentBuilderService;
    private final PropertiesService propertiesService;
    private final SentMailRepository sentMailRepository;

    public void sendM1(MailRequestDTO request) {
        request.setContent(mailContentBuilderService.sendM1());
        request.setPersonal("");
        request.setFromMail("noreply@hitract.se");
        request.setSubject("Uppdatering av våra Användarvillkor och Integritetspolicy");
        mailgunHttpService.send(request);
    }

    public void sendSpecialMail(MailRequestDTO request) {
        request.setContent(mailContentBuilderService.sendSpecialMail(request.getFirstName()));
        request.setFromMail("noreply@hitract.se");
        request.setSubject("Mailutskick");
        request.setPersonal("Hitract");
        mailgunHttpService.send(request);
    }

    public void sendPaymentReport(MailRequestDTO request) {
        request.setContent(mailContentBuilderService.paymentReport(request.getFromDate(), request.getToDate()));
        request.setFromMail("noreply@hitract.se");
        request.setSubject("Rapport hitract - ny rapport skapad");
        request.setPersonal("");
        mailgunHttpService.send(request);
    }

    public void sendPaymentReportNoData(MailRequestDTO request) {
        request.setContent(mailContentBuilderService.paymentReportNoData(request.getFromDate(), request.getToDate()));
        request.setFromMail("noreply@hitract.se");
        request.setSubject("Rapport hitract - ingen data för perioden");
        request.setPersonal("");
        mailgunHttpService.send(request);
    }

    public void sendHitClubInviteMail(MailRequestDTO request) {
        HitMemberDTO hitMember = request.getHitMemberDTO();
        HitClubSmallPushDTO hitClub = hitMember.getHitClub();
        request.setContent(mailContentBuilderService.hitClubInviteMail(hitMember));
        String hitClubName = hitClub.getHitClubName();
        request.setPersonal(hitClubName);
        request.setFromMail((hitClub.getHitClubMailName() != null ? hitClub.getHitClubMailName() : "noreply") + "@hitract.se");
        request.setSubject(hitClubName + " || " + "Din aktiveringskod " + hitMember.getActivationCode());
        mailgunHttpService.send(request);
    }

    public void sendStudentSignInMail(MailRequestDTO request) {
        request.setFromMail("login@hitract.se");
        request.setSubject(isSv(request) ? "Logga in på hitract" : "Login to hitract");
        request.setContent(mailContentBuilderService.studentSignInContent(request));
        mailgunHttpService.send(request);
    }

    public void sendStudentSignUpMail(MailRequestDTO request) {
        request.setFromMail("login@hitract.se");
        request.setSubject(isSv(request) ? "Nytt konto på hitract" : "New account on hitract");
        request.setContent(mailContentBuilderService.studentSignUpContent(request));
        mailgunHttpService.send(request);
    }

    public void sendHitClubSignInMail(MailRequestDTO request) {
        request.setFromMail("login@hitract.se");
        request.setSubject(isSv(request) ? "Logga in på hitract" : "Login to hitract");
        request.setContent(mailContentBuilderService.hitClubSignInContent(request));
        mailgunHttpService.send(request);
    }

    public void sendCompanySignInMail(MailRequestDTO request) {
        request.setFromMail("login@hitract.se");
        request.setSubject(isSv(request) ? "Logga in på hitract" : "Login to hitract");
        request.setContent(mailContentBuilderService.companySignInContent(request));
        mailgunHttpService.send(request);
    }

    public void sendCompanySignUpMail(MailRequestDTO request) {
        request.setFromMail("login@hitract.se");
        request.setSubject(isSv(request) ? "Nytt konto på hitract" : "New account on hitract");
        request.setContent(mailContentBuilderService.companySignUpContent(request));
        mailgunHttpService.send(request);
    }

    public void confirmEmail(MailRequestDTO request) {
        request.setFromMail("noreply@hitract.se");
        request.setSubject("Bekräfta din mail");
        request.setContent(mailContentBuilderService.confirmEmail(request));
        mailgunHttpService.send(request);
    }

    public void sendReceipt(MailRequestDTO request) {
        if (sentMailRepository.existsByMailTypeAndEntityTypeAndEntityId(
                MAIL_TYPE.RECEIPT, EntityType.TRANSACTION, request.getEntityId())) {
            log.debug("Receipt already sent for transactionId={}, skipping.", request.getEntityId());
            return;
        }
        request.setFromMail("noreply@hitract.se");
        request.setSubject(isSv(request) ? "Kvitto" : "Receipt");
        request.setContent(mailContentBuilderService.sendReceipt(request));
        mailgunHttpService.send(request);
    }

    public void sendNewContactInfoMail(MailRequestDTO request) {
        ContactInfoMailDTO dto = request.getContactInfoMailDTO();
        String subject = (propertiesService.isProd() ? "" : "*** TEST environment *** ")
                + (dto.getSubject() != null ? dto.getSubject() : "No subject")
                + " [#" + dto.getContactInfoId() + "]";
        request.setFromMail("info@hitract.se");
        request.setSubject(subject);
        request.setContent(mailContentBuilderService.sendContactInfo(request));
        mailgunHttpService.send(request);
    }

    public void sendErrorMail(MailRequestDTO request) {
        request.setContent(mailContentBuilderService.sendError(request.getMessage()));
        request.setFromMail("noreply@hitract.se");
        request.setSubject("hitract error");
        mailgunHttpService.send(request);
    }

    public void sendWebMemberStatusChanged(MailRequestDTO request) {
        String hitClubName = request.getHitMemberMailDTO().getHitClubName();
        String subject;
        if (request.getHitMemberMailDTO().getPaymentOptionId() == null) {
            subject = "hitract - din medlemsansökan [" + hitClubName + "]";
        } else if ("MEMBER".equals(request.getHitMemberMailDTO().getHitMemberStatus())) {
            subject = "hitract - du är medlem [" + hitClubName + "]";
        } else if ("PENDING_PAYMENT".equals(request.getHitMemberMailDTO().getHitMemberStatus())) {
            subject = "hitract - betala medlemsavgift [" + hitClubName + "]";
        } else {
            throw new RuntimeException("Could not resolve subject for WebMemberStatusChanged, status="
                    + request.getHitMemberMailDTO().getHitMemberStatus());
        }
        request.setContent(mailContentBuilderService.sendWebMemberStatusChanged(request));
        request.setFromMail("noreply@hitract.se");
        request.setSubject(subject);
        mailgunHttpService.send(request);
    }

    public void sendWebOrderPayed(MailRequestDTO request) {
        if (sentMailRepository.existsByMailTypeAndEntityTypeAndEntityId(
                MAIL_TYPE.WEB_ORDER_PAYED, EntityType.ORDER, request.getEntityId())) {
            log.debug("WebOrderPayed already sent for orderId={}, skipping.", request.getEntityId());
            return;
        }
        request.setFromMail("noreply@hitract.se");
        request.setPersonal("");
        request.setEntityType("ORDER");
        request.setContent(mailContentBuilderService.sendWebOrderPayed(
                request.getHitEventName(), request.getEntityId(),
                request.isOrderIncludesNonTickets(), request.getHitClubName()));
        mailgunHttpService.send(request);
    }

    public void sendUserProductUsed(MailRequestDTO request) {
        if (sentMailRepository.existsByMailTypeAndEntityTypeAndEntityId(
                MAIL_TYPE.USER_PRODUCT_USED, EntityType.USER_PRODUCT, request.getEntityId())) {
            log.debug("UserProductUsed already sent for userProductId={}, skipping.", request.getEntityId());
            return;
        }
        request.setFromMail("noreply@hitract.se");
        request.setPersonal("");
        request.setContent(mailContentBuilderService.sendUserProductUsed(request.getUserProductId()));
        request.setSubject("hitract - din biljett har checkats in");
        request.setEntityType("USER_PRODUCT");
        mailgunHttpService.send(request);
    }

    public void sendUserProductUnUsed(MailRequestDTO request) {
        request.setFromMail("noreply@hitract.se");
        request.setContent(mailContentBuilderService.sendUserProductUnUsed(request.getUserProductId()));
        request.setSubject("hitract - din biljett har checkats ut");
        mailgunHttpService.send(request);
    }

    public void sendOrderPayed(MailRequestDTO request) {
        request.setFromMail("noreply@hitract.se");
        request.setEntityType("ORDER");
        request.setContent(mailContentBuilderService.sendOrderPayed(request.getOrder()));
        request.setPersonal("");
        mailgunHttpService.send(request);
    }

    public void sendHitClubMemberPayMail(MailRequestDTO request) {
        request.setContent(mailContentBuilderService.sendHitClubMemberPayMail(request));
        request.setPersonal("");
        request.setEntityType("USER_PRODUCT");
        mailgunHttpService.send(request);
    }

    public void sendPayoutReportNotMatch(MailRequestDTO request) {
        request.setFromMail("noreply@hitract.se");
        request.setContent(mailContentBuilderService.sendPayoutReportNotMatch(request));
        request.setSubject("hitract - utbetalningsrapport stämmer inte");
        request.setPersonal("");
        mailgunHttpService.send(request);
    }

    public void sendChatGroupNotReadMail(MailRequestDTO request) {
        request.setFromMail("noreply@hitract.se");
        request.setContent(mailContentBuilderService.chatGroupNotSeenContent(request));
        mailgunHttpService.send(request);
    }

    private boolean isSv(MailRequestDTO request) {
        return !"en".equals(request.getLanguage());
    }
}
