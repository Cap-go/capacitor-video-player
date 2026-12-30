import AVFoundation
import Foundation

#if canImport(CapgoNativeSurfaceCore) || canImport(CapgoCapacitorNativeSurface)

final class VideoPlayerSurfaceFairPlayDelegate: NSObject, AVContentKeySessionDelegate {
    private let certificateUrl: String
    private let contentKeySpcUrl: String
    private let assetId: String?

    init(certificateUrl: String, contentKeySpcUrl: String, assetId: String?) {
        self.certificateUrl = certificateUrl
        self.contentKeySpcUrl = contentKeySpcUrl
        self.assetId = assetId
        super.init()
    }

    func contentKeySession(_ session: AVContentKeySession, didProvide keyRequest: AVContentKeyRequest) {
        handleKeyRequest(keyRequest)
    }

    func contentKeySession(
        _ session: AVContentKeySession,
        didProvideRenewingContentKeyRequest keyRequest: AVContentKeyRequest
    ) {
        handleKeyRequest(keyRequest)
    }

    private func handleKeyRequest(_ keyRequest: AVContentKeyRequest) {
        guard let certUrl = URL(string: certificateUrl),
              let spcUrl = URL(string: contentKeySpcUrl) else {
            keyRequest.processContentKeyResponseError(
                Self.makeError(code: -1, message: "Invalid FairPlay DRM URLs")
            )
            return
        }

        fetchCertificate(from: certUrl, for: keyRequest) { [weak self] certData in
            self?.requestSpcAndLicense(certData: certData, spcUrl: spcUrl, keyRequest: keyRequest)
        }
    }

    private func fetchCertificate(
        from certUrl: URL,
        for keyRequest: AVContentKeyRequest,
        onSuccess: @escaping (Data) -> Void
    ) {
        URLSession.shared.dataTask(with: certUrl) { certData, certResponse, certError in
            if let httpResponse = certResponse as? HTTPURLResponse,
               !(200...299).contains(httpResponse.statusCode) {
                keyRequest.processContentKeyResponseError(
                    Self.makeError(
                        code: -2,
                        message: "Failed to fetch FairPlay certificate (HTTP \(httpResponse.statusCode))"
                    )
                )
                return
            }
            guard let certData else {
                keyRequest.processContentKeyResponseError(
                    certError ?? Self.makeError(code: -2, message: "Failed to fetch FairPlay certificate")
                )
                return
            }
            onSuccess(certData)
        }.resume()
    }

    private func requestSpcAndLicense(
        certData: Data,
        spcUrl: URL,
        keyRequest: AVContentKeyRequest
    ) {
        let contentId = resolveContentIdentifier(from: keyRequest.identifier)
        keyRequest.makeStreamingContentKeyRequestData(
            forApp: certData,
            contentIdentifier: contentId,
            options: [AVContentKeyRequestProtocolVersionsKey: [1]]
        ) { [weak self] spcData, spcError in
            guard let spcData else {
                keyRequest.processContentKeyResponseError(
                    spcError ?? Self.makeError(code: -3, message: "Failed to create FairPlay SPC")
                )
                return
            }
            self?.exchangeSpcForCkc(spcData: spcData, spcUrl: spcUrl, keyRequest: keyRequest)
        }
    }

    private func exchangeSpcForCkc(
        spcData: Data,
        spcUrl: URL,
        keyRequest: AVContentKeyRequest
    ) {
        var request = URLRequest(url: spcUrl)
        request.httpMethod = "POST"
        request.httpBody = spcData
        request.setValue("application/octet-stream", forHTTPHeaderField: "Content-Type")

        URLSession.shared.dataTask(with: request) { ckcData, ckcResponse, ckcError in
            if let httpResponse = ckcResponse as? HTTPURLResponse,
               !(200...299).contains(httpResponse.statusCode) {
                keyRequest.processContentKeyResponseError(
                    Self.makeError(
                        code: -4,
                        message: "Failed to obtain FairPlay CKC (HTTP \(httpResponse.statusCode))"
                    )
                )
                return
            }
            guard let ckcData else {
                keyRequest.processContentKeyResponseError(
                    ckcError ?? Self.makeError(code: -4, message: "Failed to obtain FairPlay CKC")
                )
                return
            }
            let normalized = Self.normalizeCkcData(ckcData)
            let keyResponse = AVContentKeyResponse(fairPlayStreamingKeyResponseData: normalized)
            keyRequest.processContentKeyResponse(keyResponse)
        }.resume()
    }

    private func resolveContentIdentifier(from identifier: Any?) -> Data? {
        if let customAssetId = assetId?.trimmingCharacters(in: .whitespacesAndNewlines),
           !customAssetId.isEmpty {
            return customAssetId.data(using: .utf8)
        }
        if let data = identifier as? Data {
            return data.isEmpty ? nil : data
        }
        let rawString: String?
        if let url = identifier as? URL {
            rawString = url.absoluteString
        } else {
            rawString = identifier as? String
        }
        guard var trimmed = rawString?.trimmingCharacters(in: .whitespacesAndNewlines),
              !trimmed.isEmpty else {
            return nil
        }
        if trimmed.hasPrefix("skd://") {
            trimmed.removeFirst("skd://".count)
        } else if trimmed.hasPrefix("skd:") {
            trimmed.removeFirst("skd:".count)
        }
        while trimmed.hasPrefix("/") {
            trimmed.removeFirst()
        }
        return trimmed.data(using: .utf8)
    }

    private static func normalizeCkcData(_ data: Data) -> Data {
        if let object = try? JSONSerialization.jsonObject(with: data),
           let dict = object as? [String: Any] {
            for key in ["ckc", "CKC", "license", "License", "data"] {
                if let value = dict[key] as? String, let decoded = Data(base64Encoded: value) {
                    return decoded
                }
            }
        }
        if let string = String(data: data, encoding: .utf8) {
            let trimmed = string
                .trimmingCharacters(in: .whitespacesAndNewlines)
                .trimmingCharacters(in: CharacterSet(charactersIn: "\"'"))
            if let decoded = Data(base64Encoded: trimmed) {
                return decoded
            }
        }
        return data
    }

    private static func makeError(code: Int, message: String) -> NSError {
        NSError(
            domain: "VideoPlayerNativeView",
            code: code,
            userInfo: [NSLocalizedDescriptionKey: message]
        )
    }
}

#endif
