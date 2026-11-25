## 1. Phần cần trình bày trong báo cáo

Khi giảng viên hỏi:
- Zeebe là gì? Tại sao sử dụng? Nó làm gì trong hệ thống?
- Spring AI là gì? Nó đảm nhận nhiệm vụ nào? Liên kết với LLM như thế nào?
- Hệ thống lấy log của Worker bằng cách nào? Worker gửi log hay nền tảng chủ động lấy? Giao tiếp thông qua đâu?
- Agent lấy dữ liệu ở đâu để phân tích? Nó sử dụng công cụ gì? Làm sao biết phương án khắc phục thành công?
- Hệ thống được triển khai như thế nào? Các container giao tiếp và phối hợp ra sao?
Đây không còn là những câu hỏi về việc một chức năng có tồn tại hay không. Đây là những câu hỏi về cơ chế hiện thực hóa sản phẩm.

Vì vậy, mục tiêu của báo cáo nên được xác định nhu sau:
Báo cáo phải cung cấp đủ thông tin để một giảng viên chưa từng biết về hệ thống có thể đọc từ đầu đến cuối, hiểu bài toán, hình dung được sản phẩm, hiểu vai trò của từng công nghệ, nắm được cách các thành phần được xây dựng và phối hợp, đồng thời đánh giá được những giải pháp kỹ thuật mà nhóm đã thực hiện.

### 1.Tiêu chuẩn về độ sâu của báo cáo
Không giả định người đọc đã biết công nghệ hoặc hiểu cách hệ thống hoạt động. Mọi thành phần quan trọng đều phải được giải thích từ khái niệm cơ bản đến cách áp dụng thực tế trong đồ án.

Ví dụ, khi nhắc đến Zeebe, không thể chỉ viết: "Zeebe là Workflow Engine được sử dụng để thực thi quy trình BPMN và quản lý trạng thái Process Instance."
Câu này đúng nhưng chưa đủ. Người chưa biết Zeebe vẫn chưa hiểu gì nhiều.
Nội dung cần đạt đến mức:
Cấp độ	Câu hỏi mà báo cáo phải trả lời
Khái niệm	Zeebe là gì? Workflow Engine giải quyết bài toán gì?
Vai trò	Trong đồ án, Zeebe chịu trách nhiệm những công việc nào?
Lý do lựa chọn	Tại sao nhóm sử dụng Zeebe thay vì tự xây dựng engine?
Kiến trúc	Zeebe nằm ở đâu trong kiến trúc hệ thống?
Tích hợp	Platform Core kết nối và giao tiếp với Zeebe bằng cách nào?
Vận hành	Khi một quy trình được khởi chạy, Zeebe thực thi và tạo Job ra sao?
Kết quả	Nhóm sử dụng Zeebe để giải quyết được vấn đề gì?

Và tiêu chuẩn này không chỉ dành cho Zeebe mà áp dụng cho Spring AI, PostgreSQL, Redis, WebSocket, Kubernetes, ArgoCD, Client SDK, CQRS và các thành phần khác.

### 2. Đối tượng đọc là thạc sĩ/ tiến sĩ công nghệ
Cần lưu ý: Giảng viên không thiếu kiến thức công nghệ. Giảng viên chỉ chưa có thông tin về sản phẩm mà nhóm đã xây dựng.
Chúng ta cần xem giảng viên là:
- Người có nền tảng chuyên môn sâu về công nghệ thông tin, kiến trúc phần mềm và các nguyên lý kỹ thuật.
- Có khả năng hiểu nhanh các thuật ngữ và công nghệ phổ biến.
- Chưa biết kiến trúc, cách tổ chức, quyết định thiết kế và cách hiện thực cụ thể của đồ án.
- Muốn đánh giá năng lực giải quyết bài toán, chất lượng thiết kế, mức độ ứng dụng công nghệ và giá trị kỹ thuật của sản phẩm.
Do đó: Báo cáo không có nhiệm vụ dạy giảng viên kiến thức công nghệ. Báo cáo có nhiệm vụ giúp giảng viên hiểu nhóm đã vận dụng kiến thức công nghệ để xây dựng sản phẩm này như thế nào.

### 3. Phân biệt kiến thức chung và nội dung cần giải thích
Áp dụng nguyên tắc sau:
Nội dung	                            Mức độ trình bày
Pod, Deployment, Service, Ingress	    Không cần giải thích khái niệm. Chỉ sử dụng khi mô tả kiến trúc triển khai thực tế.
Docker, Kubernetes	                    Giới thiệu rất ngắn, tập trung vào cách nhóm đóng gói và triển khai sản phẩm.
REST API, WebSocket, gRPC	            Không giảng lại nguyên lý giao thức. Giải thích chúng được sử dụng ở đâu, giao tiếp giữa thành phần nào và vì sao.
Spring AI	                            Giới thiệu ngắn Spring AI là gì, sau đó tập trung vào vai trò và cách tích hợp trong hệ thống.
Zeebe	                                Giới thiệu ngắn về Workflow Engine, sau đó giải thích cách Platform Core sử dụng và tích hợp Zeebe.
CQRS, WAL, Event-driven Architecture	Không trình bày lý thuyết dài. Tập trung vào vấn đề thực tế trong hệ thống khiến nhóm lựa chọn các cơ chế đó.
AI Agent, Agent Runtime, Policy Gate	Giải thích chuyên sâu vì đây là những thành phần có tính đặc thù và chứa nhiều quyết định kỹ thuật của nhóm.
Client SDK, Job Gateway	                Giải thích chuyên sâu về kiến trúc, trách nhiệm, giao tiếp và cơ chế vận hành.

Độ sâu không được phân bổ đồng đều cho mọi công nghệ. Nó phải tỷ lệ thuận với mức độ quan trọng, tính đặc thù và giá trị kỹ thuật của thành phần trong đồ án.

### 4. Ví dụ về cách viết đúng đối tượng
Tôi lấy ba công nghệ để phân biệt rõ.

Zeebe
KHÔNG NÊN
Dành nhiều trang giải thích Workflow Engine là gì, BPMN có những ký hiệu nào, các khái niệm lý thuyết về quy trình và cách một Workflow Engine nói chung hoạt động.

NÊN
Giới thiệu Zeebe ngắn gọn, sau đó tập trung vào:
- Tại sao nhóm chọn Zeebe?
- Zeebe đảm nhận phần nào, Platform Core đảm nhận phần nào?
- Platform Core giao tiếp với Zeebe qua những cơ chế nào?
- Quy trình được triển khai và khởi chạy như thế nào?
- Zeebe tạo và phân phối Job ra sao?
- Nền tảng tiếp nhận kết quả thực thi như thế nào?
- Dữ liệu từ Zeebe được đồng bộ về hệ thống quản lý bằng cách nào?
Giảng viên không cần học lại Zeebe. Họ cần hiểu nhóm đã xây dựng một nền tảng sử dụng Zeebe như thế nào.

Spring AI
KHÔNG NÊN
Giới thiệu dài về lịch sử, hệ sinh thái, các tính năng chung và hướng dẫn sử dụng Spring AI.

NÊN
Giới thiệu ngắn:
Spring AI là framework hỗ trợ tích hợp các mô hình AI vào ứng dụng Java thông qua các giao diện thống nhất.
Sau đó tập trung vào sản phẩm:
- Spring AI nằm ở đâu trong kiến trúc AI Agent?
- SpringAiModelAdapter đảm nhận nhiệm vụ gì?
- LLM Provider được cấu hình và lựa chọn như thế nào?
- Agent truyền ngữ cảnh và Tool Specification cho mô hình ra sao?
- Phản hồi Tool Calling được Agent Runtime tiếp nhận và xử lý như thế nào?
- Vì sao việc điều phối công cụ được giữ ở Agent Runtime thay vì để Spring AI tự thực thi?
Đây mới là nội dung có giá trị đối với việc đánh giá đồ án.

Kubernetes
KHÔNG NÊN
Giải thích Pod là gì, Deployment là gì, Service là gì, Ingress là gì.

NÊN
Trình bày kiến trúc triển khai thực tế của sản phẩm:
- Những thành phần nào được đóng gói và triển khai độc lập?
- Platform Core, Zeebe, PostgreSQL, Redis và các service vệ tinh được bố trí như thế nào?
- Các thành phần giao tiếp với nhau ra sao?
- Cấu hình môi trường và thông tin kết nối được quản lý như thế nào?
- Nhóm sử dụng ArgoCD để triển khai và đồng bộ hệ thống ra sao?
Không cần dạy Kubernetes. Chỉ cần cho giảng viên thấy hệ thống của nhóm được triển khai thực tế như thế nào.

Tóm lại, mục tiêu: Không viết báo cáo để người chưa biết công nghệ có thể học công nghệ. Viết báo cáo để người có chuyên môn có thể hiểu sâu sản phẩm mà không cần phải tự suy đoán những gì nhóm đã làm.


## CẤU TRÚC BÁO CÁO ĐỀ XUẤT

MỞ ĐẦU
1. Lý do chọn đề tài
2. Mục tiêu thực hiện
3. Đối tượng và phạm vi nghiên cứu
4. Phương pháp nghiên cứu và triển khai
5. Kết quả đạt được và đóng góp chính
6. Bố cục báo cáo
Phần Mở đầu cần giúp giảng viên hiểu nhóm giải quyết vấn đề gì, đặt ra mục tiêu nào và đã xây dựng được những thành phần nào. Không nên dành quá nhiều dung lượng để giải thích bối cảnh Microservices ở mức giáo khoa.

CHƯƠNG 1. BÀI TOÁN ĐIỀU PHỐI QUY TRÌNH VÀ ĐỊNH HƯỚNG GIẢI PHÁP
Mục tiêu chương: Giải thích lý do cần xây dựng nền tảng này, vấn đề cụ thể mà nhóm muốn giải quyết và cách tiếp cận được lựa chọn.
1.1. Bài toán điều phối quy trình nghiệp vụ trên kiến trúc Microservices
Trình bày ngắn gọn bối cảnh: một quy trình nghiệp vụ có thể cần nhiều service phối hợp, có các bước xử lý đồng bộ, bất đồng bộ và cần chờ sự kiện từ bên ngoài.
1.2. Những hạn chế khi điều phối quy trình phân tán
Tập trung vào những vấn đề mà sản phẩm hướng đến giải quyết:
- Logic điều phối bị phân tán trong các service.
- Khó theo dõi trạng thái tổng thể của một quy trình.
- Khó quản lý các tác vụ đang chờ, thất bại hoặc bị gián đoạn.
- Khó thay đổi quy trình mà không ảnh hưởng nhiều service.
- Khó truy vết và xử lý sự cố xuyên suốt nhiều service.
1.3. Mục tiêu và phạm vi giải quyết
Xác định rõ nhóm xây dựng nền tảng để:
- Thiết lập và quản lý quy trình tập trung.
- Điều phối hoạt động giữa các service.
- Theo dõi trạng thái thực thi.
- Hỗ trợ quản lý sự cố và vận hành thông minh bằng AI.
Đồng thời xác định những phần không thuộc phạm vi, chẳng hạn nền tảng không thay thế logic nghiệp vụ chuyên biệt bên trong từng service.
1.4. Định hướng giải pháp
Giới thiệu mô hình giải pháp tổng quát: xây dựng Platform Core, tích hợp Workflow Engine, cung cấp Client SDK cho các service vệ tinh và bổ sung phân hệ AI hỗ trợ vận hành.
1.5. Phân định trách nhiệm giữa các thành phần
Đây là nội dung quan trọng để giảng viên hiểu đúng bản chất sản phẩm:
- Platform Core: Quản lý tập trung, cung cấp API, kiểm soát tích hợp và điều phối.
- Zeebe: Thực thi quy trình BPMN và quản lý trạng thái thực thi.
- Satellite Services: Thực hiện logic nghiệp vụ của từng tác vụ.
- AI Subsystem: Hỗ trợ phát hiện, phân tích và xử lý một số vấn đề trong quá trình vận hành.
Không cần giải thích lại Microservices hay BPMN là gì. Cần làm rõ vì sao nhóm phân chia trách nhiệm như vậy.

CHƯƠNG 2. TỔNG QUAN SẢN PHẨM VÀ NĂNG LỰC NỀN TẢNG
Mục tiêu chương: Sau khi đọc chương này, giảng viên phải hình dung được sản phẩm của nhóm gồm những gì, phục vụ những hoạt động nào và được vận hành ra sao.
2.1. Giới thiệu sản phẩm
Trình bày tên sản phẩm, mục đích, đối tượng sử dụng và vai trò của nền tảng trong một hệ thống Microservices.
2.2	Tổng quan công nghệ sử dụng (bổ sung)
Nguyên tắc cho mục này: Chỉ cần tên, logo và vai trò ngắn gọn. Không giải thích Java là gì, Spring Boot hoạt động thế nào hay Kubernetes có kiến trúc ra sao. Những công nghệ cần phân tích sâu sẽ được giải thích ở Chương 3 và Chương 4, gắn trực tiếp với cách nhóm ứng dụng chúng trong sản phẩm.

Như vậy, phần công nghệ vừa đáp ứng nhu cầu quan sát nhanh của giảng viên, vừa không làm báo cáo quay lại kiểu liệt kê lý thuyết công nghệ truyền thống.
2.2. Các đối tượng tương tác với nền tảng
Giới thiệu những đối tượng chính:
- Platform Admin.
- Process Owner.
- Operator.
- Satellite Services.
- Hệ thống bên ngoài.
Không cần lập bảng đặc tả Actor dài như báo cáo cũ. Chỉ cần giải thích vai trò và mối quan hệ của từng đối tượng với nền tảng.
2.3. Bản đồ năng lực của sản phẩm
Thay vì liệt kê hàng chục Use Case, nhóm chức năng thành các năng lực chính:
Nhóm năng lực	Nội dung
Quản lý quy trình	Quản lý Process Definition, phiên bản và trạng thái quy trình
Quản lý thực thi	Khởi tạo, theo dõi và quản lý Process Instance
Điều phối tác vụ	Quản lý Job, Worker và Incident
Tích hợp dịch vụ	Đăng ký Satellite Service, cấp quyền Topic và kết nối Client SDK
Quản trị nền tảng	Người dùng, vai trò, Team và cấu hình hệ thống
Tích hợp bên ngoài	Inbound Webhook, Outbound Webhook
Vận hành thông minh	Incident Agent, BPMN Review và giám sát hiệu năng

Nội dung của bảng chỉ đóng vai trò giúp giảng viên nắm phạm vi sản phẩm. Không cần đi vào từng thao tác CRUD.
2.4. Cách thức hoạt động tổng thể
Trình bày một luồng tổng quan xuyên suốt:
1. Process Owner thiết lập và triển khai quy trình.
2. Platform Core tiếp nhận yêu cầu khởi tạo quy trình.
3. Zeebe thực thi quy trình và phát sinh các Job.
4. Platform Core phân phối Job đến Worker thuộc các Satellite Services.
5. Worker thực hiện nghiệp vụ và phản hồi kết quả.
6. Nền tảng đồng bộ trạng thái và cung cấp khả năng giám sát.
7. Khi có bất thường, phân hệ AI có thể tham gia phân tích và xử lý.
Nên có một sơ đồ duy nhất mô tả vòng đời này. Đây là sơ đồ giúp người đọc kết nối toàn bộ những nội dung kỹ thuật sẽ xuất hiện trong các chương sau.
2.5. Giao diện quản trị và các khu vực chức năng
Chọn một số giao diện đại diện, chia theo nhóm:
- Quản lý quy trình và phiên bản.
- Giám sát Process Instance.
- Quản lý Service và Worker.
- Giám sát Incident.
- Cấu hình AI và kiểm duyệt hành động.
Chỉ sử dụng những hình ảnh giúp người đọc hình dung được sản phẩm. Không cần đưa toàn bộ ảnh giao diện vào báo cáo chính.

CHƯƠNG 3. KIẾN TRÚC NỀN TẢNG VÀ CÁC CƠ CHẾ ĐIỀU PHỐI CỐT LÕI
Chương trọng tâm kỹ thuật
Mục tiêu chương: Giúp giảng viên hiểu nhóm đã xây dựng nền tảng như thế nào, các thành phần phối hợp ra sao và những quyết định kỹ thuật quan trọng được hiện thực bằng cách nào.

Đây nên là một trong những chương có chiều sâu lớn nhất báo cáo.
3.1. Kiến trúc tổng thể hệ thống
Trình bày kiến trúc thực tế của sản phẩm theo các thành phần:
- Admin UI.
- Platform Core.
- Zeebe Workflow Engine.
- Client SDK.
- Satellite Services.
- PostgreSQL.
- Redis.
Giải thích trách nhiệm của từng thành phần và các kênh giao tiếp giữa chúng.
3.2. Vai trò của Zeebe và cơ chế tích hợp Workflow Engine
Đây là mục rất quan trọng vì giảng viên có thể đặt câu hỏi: Zeebe là gì, nhóm sử dụng nó để làm gì và nhóm thực sự đã xây dựng phần nào?

Nội dung nên tập trung vào:
- Vai trò của Zeebe trong nền tảng.
- Phần việc Zeebe đảm nhiệm và phần việc Platform Core đảm nhiệm.
- Cách triển khai Process Definition từ Platform Core lên Zeebe.
- Cách khởi tạo và theo dõi Process Instance.
- Cách Zeebe phát sinh Job và phản hồi trạng thái.
- Cách Platform Core giao tiếp với Zeebe thông qua gRPC và Event Stream.
Cần nhấn mạnh rằng nhóm sử dụng Zeebe làm Workflow Engine, không tự xây dựng một Workflow Engine mới.
3.3. Platform Core và vai trò điều phối trung tâm
Giải thích cách Platform Core được xây dựng để kết nối các thành phần:
- Quản lý Process Definition và Process Instance.
- Tiếp nhận yêu cầu thực thi.
- Quản lý Service, Worker và Topic Permission.
- Điều phối Job giữa Zeebe và Satellite Services.
- Quản lý thông tin vận hành và dữ liệu phục vụ giao diện quản trị.
Không cần liệt kê toàn bộ Controller, Service, Repository hoặc DTO. Chỉ phân tích những module có ý nghĩa kiến trúc.
3.4. Kiến trúc Client SDK và Job Gateway
Trình bày cách một service vệ tinh tham gia vào nền tảng:
- Khởi tạo Client SDK và xác thực kết nối.
- Đăng ký Worker và Topic được phép xử lý.
- Duy trì kết nối WebSocket.
- Nhận Job và chuyển đến Handler tương ứng.
- Phản hồi kết quả Complete, Fail hoặc BPMN Error.
Nên có một sơ đồ tuần tự mô tả từ lúc Worker kết nối cho đến khi Job được hoàn thành.
3.5. Cơ chế Worker-driven Pull và Backpressure
Đây là giải pháp kỹ thuật đặc thù, nên được trình bày thành một mục riêng thay vì chỉ nhắc thoáng qua trong kiến trúc.

Cần giải thích:
- Cách Worker khai báo năng lực xử lý.
- Cách Platform Core xác định Worker có thể nhận thêm Job hay không.
- Cách hệ thống phân phối Job dựa trên khả năng tiếp nhận thực tế.
- Điều gì xảy ra khi toàn bộ Worker đã đạt giới hạn xử lý.
- Cách hàng đợi nội bộ giúp hạn chế việc đẩy quá nhiều Job xuống service vệ tinh.
Đặc biệt, nên làm rõ lý do nhóm lựa chọn mô hình này và vấn đề mà nó giải quyết.
3.6. Zeebe Export Pipeline và cơ chế đồng bộ dữ liệu
Trình bày cơ chế đồng bộ dữ liệu từ Workflow Engine về Platform Core:
1. Zeebe Exporter phát sinh sự kiện.
2. Event Buffer/WAL tiếp nhận và lưu đệm.
3. State Reducer xử lý sự kiện để tái tạo trạng thái.
4. Projection Workers tổng hợp thay đổi và ghi xuống PostgreSQL.
5. WebSocket Publisher cập nhật giao diện theo thời gian thực.
Từ đó giải thích cách nhóm sử dụng CQRS để tách luồng thực thi với luồng truy vấn.

Không nên chỉ đưa sơ đồ kiến trúc rồi mô tả chung chung. Cần giải thích tại sao không ghi từng sự kiện trực tiếp xuống cơ sở dữ liệu, cách xử lý batch UPSERT và vai trò của Read Model.
3.7. Cơ chế tích hợp, bảo mật và kiểm soát truy cập
Tập trung vào cách hệ thống thực hiện:
- Xác thực Satellite Service.
- Cấp phát và thu hồi credential.
- Kiểm soát quyền đăng ký và xử lý Topic.
- Phân quyền quản trị và giới hạn phạm vi dữ liệu.
- Tiếp nhận, xác thực và xử lý sự kiện từ hệ thống bên ngoài.
Các chi tiết triển khai Inbound Webhook với PayOS sẽ được minh họa sâu hơn ở Chương 5.

CHƯƠNG 4. PHÂN HỆ AI VÀ CƠ CHẾ VẬN HÀNH THÔNG MINH
Chương trọng tâm kỹ thuật
Mục tiêu chương: Giải thích rõ AI được tích hợp vào sản phẩm để thực hiện nhiệm vụ gì, lấy dữ liệu từ đâu, sử dụng công cụ nào, được phép hành động đến mức nào và làm sao xác định hành động đã thành công.

Không nên chỉ giới thiệu AI Agent là một tác nhân có khả năng tự suy luận. Giảng viên cần hiểu cơ chế thực thi thực tế của nhóm.
4.1. Tổng quan phân hệ AI
Giới thiệu kiến trúc và phạm vi của phân hệ AI.

Nên phân biệt rõ ba nhóm năng lực:
1. Incident Agent: Điều tra và hỗ trợ xử lý sự cố vận hành.
2. BPMN Review: Phân tích quy trình BPMN và đề xuất bản vá.
3. Performance Monitoring: Theo dõi tín hiệu hiệu năng và phát hiện bất thường.
Không nên gộp cả ba thành một chức năng AI Agent duy nhất, vì chúng có mục đích và cơ chế hoạt động khác nhau.
4.2. Tích hợp mô hình ngôn ngữ thông qua Spring AI
Giới thiệu Spring AI ở mức vừa đủ, sau đó tập trung vào cách nhóm ứng dụng:
- Cấu hình nhà cung cấp mô hình AI.
- Quản lý model theo môi trường triển khai.
- Tích hợp với LLM thông qua ChatClient.
- Chuyển đổi dữ liệu giữa Agent Runtime và mô hình.
- Định nghĩa và cung cấp các công cụ để mô hình có thể yêu cầu thực hiện.
Điểm cần làm rõ là Spring AI đóng vai trò lớp tích hợp với mô hình; còn việc quản lý phiên, giới hạn thực thi, điều phối Tool và kiểm soát hành động thuộc về hệ thống Agent Runtime của nhóm.
4.3. Agent Runtime và cơ chế thực thi Tool
Trình bày cách nhóm kiểm soát vòng đời của một phiên Agent:
- Khởi tạo và quản lý phiên làm việc.
- Quản lý ngữ cảnh và lịch sử tương tác.
- Giới hạn số bước suy luận và lượng token.
- Tiếp nhận yêu cầu gọi Tool.
- Phân loại công cụ đọc dữ liệu và công cụ thực thi hành động.
- Quản lý thời gian thực thi và trạng thái phiên.
Đây là phần thể hiện nhóm không đơn thuần gửi prompt đến LLM mà có xây dựng một lớp Runtime để kiểm soát hoạt động của Agent.
4.4. Incident Agent – Điều tra và khắc phục sự cố
Đây nên là phần có chiều sâu lớn nhất trong chương AI.
4.4.1. Cơ chế phát hiện và tạo hồ sơ sự cố
Giải thích các tín hiệu được sử dụng để phát hiện sự cố, cách phân loại và gộp những tín hiệu trùng lặp.
4.4.2. Thu thập ngữ cảnh và bằng chứng điều tra
Giải thích Agent lấy dữ liệu từ đâu:
- Thông tin Incident.
- Process Instance và Job.
- Lịch sử thực thi.
- Thông báo lỗi.
- Thông tin Worker.
- Log phục vụ điều tra.
Đặc biệt, cần có một mục riêng giải thích cách thu thập log Worker.

Mô tả cụ thể cơ chế Context Pull:
1. Agent gọi Tool get_worker_logs với thông tin Job cần điều tra.
2. Platform Core xác định Worker đang xử lý Job.
3. Core gửi ContextPullRequest đến Worker thông qua WebSocket.
4. SDK lấy log trong bộ đệm của Job, lọc theo khoảng thời gian và giới hạn số dòng.
5. Log được định dạng và che giấu dữ liệu nhạy cảm trước khi trả về.
6. Platform Core trả kết quả cho Agent sử dụng trong quá trình chẩn đoán.
Cần nêu cả giới hạn: đây là cơ chế lấy log theo ngữ cảnh Job do SDK quản lý, không đồng nghĩa với việc nền tảng tự động thu thập toàn bộ console log hoặc mọi tệp log trên máy Worker. core.txt

4.4.3. Phân tích nguyên nhân và đề xuất phương án
Trình bày cách Agent sử dụng ngữ cảnh đã thu thập để phân tích nguyên nhân và lựa chọn phương án xử lý.
4.4.4. Policy Gate và kiểm soát hành động
Đây là nội dung rất cần thiết để thể hiện tính an toàn của hệ thống:
- Kiểm tra quyền thực thi.
- Kiểm tra phạm vi ảnh hưởng.
- Đánh giá mức độ rủi ro.
- Kiểm soát số lượng hành động được phép.
- Quyết định tự động thực hiện, yêu cầu phê duyệt hoặc từ chối.
4.4.5. Human-in-the-loop và cơ chế phê duyệt
Giải thích tình huống nào Agent được phép tự động xử lý, tình huống nào cần người vận hành phê duyệt và cách phản hồi của người duyệt ảnh hưởng đến quá trình xử lý.
4.4.6. Kiểm chứng kết quả và lưu trữ kinh nghiệm xử lý
Giải thích cách hệ thống kiểm tra kết quả sau khi thực thi, phân biệt thành công, thất bại và chưa đủ bằng chứng; sau đó ghi nhận lịch sử xử lý và những trường hợp đã được xác minh.
4.5. BPMN Review – Phân tích và đề xuất sửa đổi quy trình
Trình bày:
- Thời điểm hệ thống thực hiện kiểm tra BPMN.
- Cách phát hiện các vấn đề trong cấu trúc quy trình.
- Vai trò của kiểm tra theo quy tắc và LLM.
- Cách tạo đề xuất bản vá.
- Cách người dùng xem trước, lựa chọn và áp dụng đề xuất.
Cần nhấn mạnh đây là chức năng hỗ trợ kiểm tra và đề xuất sửa đổi, không nên mô tả thành khả năng tự động thay đổi quy trình mà không có sự kiểm soát phù hợp.
4.6. Performance Monitoring – Giám sát và phân tích hiệu năng
Trình bày cách hệ thống thu thập và phân tích các tín hiệu như độ trễ, thông lượng, retry rate và trạng thái Worker; so sánh với baseline, phát hiện dấu hiệu bất thường và xem xét các thay đổi gần thời điểm xảy ra bất thường.

Làm rõ vai trò của phần phân tích này trong việc cung cấp thông tin vận hành, không đánh đồng nó với Incident Agent tự động thực hiện remediation. Mã nguồn có các thành phần xử lý baseline và các tín hiệu hiệu năng như P95/P99 latency, throughput và retry rate. core.txt

4.7. Cấu hình và quản lý AI theo môi trường
Trình bày cách cấu hình mô hình, thông tin kết nối, API key và chính sách kích hoạt AI theo từng môi trường.

CHƯƠNG 5. TRIỂN KHAI, MINH HỌA VÀ ĐÁNH GIÁ SẢN PHẨM
Mục tiêu chương: Chứng minh những nội dung đã trình bày ở các chương trước thực sự được xây dựng, tích hợp và vận hành như thế nào.
5.1. Kiến trúc triển khai thực tế
Trình bày sơ đồ triển khai và các thành phần thực tế:
- Platform Core.
- Zeebe.
- PostgreSQL và Redis.
- Các Satellite Services.
- Frontend.
- Các thành phần AI liên quan.
Giới thiệu Docker, Kubernetes và công cụ triển khai ở mức thể hiện cách nhóm tổ chức sản phẩm. Không cần hướng dẫn Pod, Deployment, Service hay Ingress hoạt động như thế nào.
5.2. Môi trường và cấu hình triển khai
Trình bày phiên bản công nghệ, các thành phần hạ tầng và cách chúng được kết nối.

Ví dụ, báo cáo hiện tại đã có thông tin về Spring Boot 3.3, Java 21, Zeebe/Camunda 8, PostgreSQL 16, Redis 7, Angular 22, năm Satellite Services và PayOS Sandbox. Có thể giữ những thông tin này nhưng cần trình bày theo vai trò trong môi trường chạy thực tế. Nhom11_NenTangQuanLyQuyTrinh.docx

5.3. Phương pháp kiểm thử và đánh giá
Nêu cách nhóm kiểm tra sản phẩm:
- Kiểm thử chức năng.
- Kiểm thử tích hợp giữa Platform Core và Zeebe.
- Kiểm thử tích hợp Client SDK và Worker.
- Kiểm thử luồng đồng bộ trạng thái.
- Kiểm thử các kịch bản AI.
- Đánh giá các giới hạn và tình huống lỗi.
Chỉ đưa các chỉ số hiệu năng khi có dữ liệu đo thực tế.
5.4. Kịch bản minh họa: Quy trình mua hàng tích hợp PayOS
Đây là kịch bản chính để chứng minh nền tảng điều phối được một quy trình nghiệp vụ thực tế.

Trình bày:
- Các service tham gia.
- Cách khởi tạo Process Instance.
- Cách Zeebe phát sinh Job.
- Cách Platform Core phân phối Job.
- Cách các Worker xử lý nghiệp vụ.
- Cách PayOS gửi Inbound Webhook.
- Cách Core xác thực sự kiện và Correlate Message để tiếp tục quy trình.
Nên có sơ đồ tuần tự tổng thể, sau đó sử dụng ảnh giao diện và Event Log làm bằng chứng.
5.5. Minh họa cơ chế tích hợp và điều phối Job
Sử dụng kết quả thực tế để chứng minh:
- Worker đăng ký và duy trì kết nối.
- Worker nhận và hoàn thành Job.
- Job được phân phối phù hợp với năng lực xử lý.
- Trạng thái thực thi được đồng bộ về Platform Core.
Nếu nhóm có kết quả kiểm thử Backpressure và đồng bộ dữ liệu, hãy đưa kết quả vào đây thay vì chỉ mô tả cơ chế ở Chương 3.
5.6. Minh họa các năng lực AI
Có thể chia thành ba kịch bản:

Kịch bản 1 – Incident Agent: Phát hiện sự cố, thu thập bằng chứng, lấy log Worker, đề xuất hành động, kiểm soát phê duyệt và kiểm chứng kết quả.

Kịch bản 2 – BPMN Review: Đưa vào một quy trình có vấn đề, xem các cảnh báo và đề xuất bản vá, sau đó minh họa thao tác xem trước và áp dụng.

Kịch bản 3 – Performance Monitoring: Minh họa dữ liệu hiệu năng, baseline, phát hiện bất thường và thông tin phân tích được tạo ra.

Cần phân biệt rõ kịch bản nào đã chạy thử và có bằng chứng, kịch bản nào mới dừng ở mức hiện thực chức năng. Không nên biến mô tả chức năng thành tuyên bố đã kiểm thử thành công.
5.7. Đánh giá kết quả và giới hạn của sản phẩm
Đánh giá theo những mục tiêu đã đặt ra ở Chương 1:
- Mức độ hoàn thiện của nền tảng.
- Khả năng điều phối quy trình nhiều service.
- Khả năng theo dõi và đồng bộ trạng thái.
- Khả năng tích hợp và kiểm soát Worker.
- Khả năng hỗ trợ vận hành bằng AI.
- Những hạn chế còn tồn tại.
5.8. Hướng cải thiện
Nêu các hạn chế và hướng phát triển có cơ sở, chẳng hạn mở rộng khả năng tương thích Workflow Engine, hoàn thiện xác thực tập trung, bổ sung công cụ giám sát và cải thiện trải nghiệm thiết kế BPMN.

KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN
1. Tổng kết bài toán và giải pháp.
2. Các kết quả chính đã đạt được.
3. Những đóng góp kỹ thuật nổi bật.
4. Các hạn chế còn tồn tại.
5. Hướng phát triển trong tương lai.
PHỤ LỤC
Chỉ giữ những tài liệu có giá trị tra cứu hoặc xác minh kỹ thuật:
- Phụ lục A: Danh sách Use Case tổng hợp.
- Phụ lục B: Sơ đồ dữ liệu hoặc ERD chi tiết.
- Phụ lục C: Một số API, payload hoặc cấu hình tích hợp quan trọng.
- Phụ lục D: Sơ đồ tuần tự và luồng xử lý bổ sung.
- Phụ lục E: Hình ảnh giao diện hoặc kết quả kiểm thử bổ sung.
Không nhất thiết phải đưa toàn bộ nội dung cũ vào phụ lục. Những bảng hoặc sơ đồ không còn giúp người đọc hiểu hay đánh giá sản phẩm thì nên loại bỏ.

Tổng kết định hướng của cấu trúc mới
Mạch nội dung của báo cáo
1. Chương 1 – Vì sao cần sản phẩm này?

   Xác định bài toán, mục tiêu và định hướng giải quyết.
2. Chương 2 – Sản phẩm của nhóm là gì?

   Giúp giảng viên hình dung tổng thể các năng lực và cách sản phẩm vận hành.
3. Chương 3 – Nhóm đã xây dựng nền tảng như thế nào?

   Đi sâu vào Zeebe, Platform Core, Client SDK, Job Gateway, Backpressure và Export Pipeline.
4. Chương 4 – AI được tích hợp và kiểm soát ra sao?

   Làm rõ Spring AI, Agent Runtime, Incident Agent, Worker Log, Policy Gate và các năng lực AI khác.
5. Chương 5 – Sản phẩm thực sự hoạt động như thế nào?

   Minh chứng triển khai, tích hợp PayOS, vận hành Worker, các kịch bản AI và kết quả đánh giá.