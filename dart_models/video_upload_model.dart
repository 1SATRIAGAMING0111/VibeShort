class VideoUploadModel {
  final String id;
  final String localPath;
  final String title;
  final String musicTitle;
  final String hashtags;
  final double progress;
  final String status; // 'idle', 'uploading', 'success', 'failed'
  final String? error;
  final int timestamp;

  VideoUploadModel({
    required this.id,
    required this.localPath,
    required this.title,
    required this.musicTitle,
    required this.hashtags,
    this.progress = 0.0,
    this.status = 'idle',
    this.error,
    required this.timestamp,
  });

  factory VideoUploadModel.fromJson(Map<String, dynamic> json) {
    return VideoUploadModel(
      id: json['id'] as String? ?? '',
      localPath: json['localPath'] as String? ?? '',
      title: json['title'] as String? ?? '',
      musicTitle: json['musicTitle'] as String? ?? '',
      hashtags: json['hashtags'] as String? ?? '',
      progress: (json['progress'] as num?)?.toDouble() ?? 0.0,
      status: json['status'] as String? ?? 'idle',
      error: json['error'] as String?,
      timestamp: json['timestamp'] as int? ?? DateTime.now().millisecondsSinceEpoch,
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'id': id,
      'localPath': localPath,
      'title': title,
      'musicTitle': musicTitle,
      'hashtags': hashtags,
      'progress': progress,
      'status': status,
      'error': error,
      'timestamp': timestamp,
    };
  }

  VideoUploadModel copyWith({
    String? id,
    String? localPath,
    String? title,
    String? musicTitle,
    String? hashtags,
    double? progress,
    String? status,
    String? error,
    int? timestamp,
  }) {
    return VideoUploadModel(
      id: id ?? this.id,
      localPath: localPath ?? this.localPath,
      title: title ?? this.title,
      musicTitle: musicTitle ?? this.musicTitle,
      hashtags: hashtags ?? this.hashtags,
      progress: progress ?? this.progress,
      status: status ?? this.status,
      error: error ?? this.error,
      timestamp: timestamp ?? this.timestamp,
    );
  }
}
