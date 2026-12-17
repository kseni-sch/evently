import AuthenticationServices
import Shared
import SwiftUI
import UIKit

struct ComposeView: UIViewControllerRepresentable {
    func makeCoordinator() -> Coordinator {
        Coordinator()
    }

    func makeUIViewController(context: Context) -> UIViewController {
        let controller = MainViewControllerKt.MainViewController(authenticationWindow: context.coordinator)
        context.coordinator.controller = controller
        return controller
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}

    final class Coordinator: NSObject, AuthenticationWindow, ASWebAuthenticationPresentationContextProviding {
        weak var controller: UIViewController?
        private var session: ASWebAuthenticationSession?
        private weak var anchor: UIWindow?

        func open(url: String) -> Bool {
            guard session == nil, let url = URL(string: url),
                  let window = controller?.viewIfLoaded?.window else {
                return false
            }

            anchor = window
            let session = ASWebAuthenticationSession(
                url: url,
                callback: .customScheme(EventlyRedirect.shared.scheme)
            ) { [weak self] callback, _ in
                DispatchQueue.main.async {
                    self?.session = nil
                    if let callback {
                        EventlyRedirect.shared.accept(url: callback.absoluteString)
                    }
                }
            }
            session.presentationContextProvider = self
            self.session = session
            if !session.start() {
                self.session = nil
                return false
            }
            return true
        }

        func presentationAnchor(for session: ASWebAuthenticationSession) -> ASPresentationAnchor {
            anchor ?? ASPresentationAnchor()
        }
    }
}

struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea()
            .onOpenURL { url in
                EventlyRedirect.shared.accept(url: url.absoluteString)
            }
    }
}
