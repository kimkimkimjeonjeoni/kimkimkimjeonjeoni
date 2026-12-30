package com.kimkimkimjeonjeoni.infra.s3;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CommonErrorCode;

import io.awspring.cloud.s3.S3Resource;
import io.awspring.cloud.s3.S3Template;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CopyObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Slf4j
@Component
public class S3ImageClient {

	// 속성
	private static final Map<String, String> EXTENSIONS = Map.of("image/jpeg", "jpg", "image/png", "png", "image/webp",
		"webp");
	private static final long MAX_SIZE = 10 * 1024 * 1024;

	private final S3Template s3Template;
	private final String bucket;
	private final String baseUrl;
	private final S3Presigner s3Presigner;
	private final S3Client s3Client;

	// 생성자
	public S3ImageClient(S3Template s3Template,
		@Value("${aws.s3.bucket}")
		String bucket,
		@Value("${aws.cloudfront.domain}")
		String domain, S3Presigner s3Presigner,
		S3Client s3Client) {
		this.s3Template = s3Template;
		this.bucket = bucket;
		this.baseUrl = "https://" + domain + "/";
		this.s3Presigner = s3Presigner;
		this.s3Client = s3Client;
	}

	// 기능

	/**
	 * 업로드 url 발급
	 *
	 * @param directory 저장할 폴더
	 * @param contentType 올릴 파일의 종류
	 * @param contentLength 파일 크기(바이트)
	 * @return 업로드 URL, key 값
	 */
	public PresignedUpload createUploadUrl(String directory, String contentType, long contentLength) {

		// 1. 형식 검사 -> 값이 null or 허용 목록에 x -> error
		if (contentType == null || !EXTENSIONS.containsKey(contentType)) {
			throw new BusinessException(CommonErrorCode.INVALID_INPUT);
		}

		// +) 크기 검사 -> 0 이하 or 최대 크기 초과 -> error
		if (contentLength <= 0 || contentLength > MAX_SIZE) {
			throw new BusinessException(CommonErrorCode.INVALID_INPUT);
		}

		// 2. 파일 경로 생성
		String key = "tmp/" + directory + "/" + UUID.randomUUID() + "." + EXTENSIONS.get(contentType);

		// 3. URL 생성
		PutObjectRequest putRequest = PutObjectRequest.builder()
			.bucket(bucket)
			.key(key)
			.contentType(contentType)
			.contentLength(contentLength) // 이 크기로만 업로드 가능 (다른 크기 불가능)
			.ifNoneMatch("*") // 아직 파일이 없을 때만 저장한다.
			.build();

		// 4. 서명된 URL 생성 (서명 이유 -> 클라이언트에게 AWS 비밀키를 주지 않고도 정해진 파일 하나만 올리게 하기 위함)
		URL url = s3Presigner.presignPutObject(presign -> presign // 서버의 AWS 권한으로 업로드 요청에 미리 서명
			.signatureDuration(Duration.ofMinutes(5)) // 서명 5분간 유효
			.putObjectRequest(putRequest)) // 1에서 만든 요청서에 서명
			.url(); // 서명 결과에서 url만 꺼냄

		// 5. 결과 반환
		return new PresignedUpload(url.toString(), key);
	}

	// 올라온 파일 검사후 조회용 URL 반환

	/**
	 * 클라이언트가 s3에 올린 파일을 검사하고, 통과하면 조회용 url을 돌려주는 메서드이다.
	 *
	 * @param directory 허용할 폴더
	 * @param key 클라이언트가 보낸 경로(Key)
	 * @return 조회용 url
	 */
	public String confirmUpload(String directory, String key) {

		// 1. key 값 검증
		// key null, 허용할 폴더 파일 x, s3 파일 x -> error
		if (key == null || !key.startsWith("tmp/" + directory + "/") || !s3Template.objectExists(bucket, key)) {
			throw new BusinessException(CommonErrorCode.INVALID_INPUT);
		}

		// 2. 크기 검사
		try {
			// s3의 파일을 가리키는 객체 가져오기
			S3Resource resource = s3Template.download(bucket, key);

			// 파일 크기 > max_size -> error
			if (resource.contentLength() > MAX_SIZE) {
				throw new BusinessException(CommonErrorCode.INVALID_INPUT);
			}

			// 3. 형식 검사
			try (InputStream in = resource.getInputStream()) {

				// 앞의 12자리 바이트로 형식 검사, 허용 형식 x -> error
				if (!key.endsWith("." + findExtension(in.readNBytes(12)))) {
					throw new BusinessException(CommonErrorCode.INVALID_INPUT);
				}
			}
		} catch (BusinessException e) {
			try {
				s3Template.deleteObject(bucket, key);
			} catch (RuntimeException deleteError) {
				// 삭제가 실패해도 원래의 입력 오류를 그대로 던진다.
				log.warn("이미지 삭제 실패: {}", key, deleteError);
			}
			throw e;
		} catch (IOException e) {
			log.error("이미지 검사 실패: {}", key, e);
			throw new BusinessException(CommonErrorCode.INTERNAL_SERVER_ERROR);
		}

		String newKey = directory + "/" + UUID.randomUUID() + key.substring(key.lastIndexOf('.'));

		// 요청서 작성 후 S3에 실제로 전송
		s3Client.copyObject(CopyObjectRequest.builder()
			.sourceBucket(bucket)
			.sourceKey(key)
			.destinationBucket(bucket)
			.destinationKey(newKey)
			.build());

		return baseUrl + newKey;

	}

	// 삭제
	public void remove(String imageUrl) {
		if (imageUrl == null || !imageUrl.startsWith(baseUrl)) {
			return;
		}
		try {
			s3Template.deleteObject(bucket, imageUrl.substring(baseUrl.length()));
		} catch (RuntimeException e) {
			log.warn("이미지 삭제 실패: {}", imageUrl, e);
		}
	}

	// 파일 앞부분 바이트로 형식 판별
	// jpg, png, webp 외 업로드 불가
	private String findExtension(byte[] bytes) {

		// 파일 내용의 맨 앞 최대 12바이트를 문자열로 바꿔 head에 담는다.
		// StandardCharsets.ISO_8859_1 -> 1바이트를 글자 1개로 그대로 바꾸는 방식
		String head = new String(bytes, 0, Math.min(bytes.length, 12), StandardCharsets.ISO_8859_1);

		if (head.startsWith("\u00FF\u00D8\u00FF")) {
			return "jpg";
		}
		if (head.startsWith("\u0089PNG\r\n\u001A\n")) {
			return "png";
		}
		if (head.length() == 12 && head.startsWith("RIFF") && head.endsWith("WEBP")) {
			return "webp";
		}
		throw new BusinessException(CommonErrorCode.INVALID_INPUT);

	}
}
