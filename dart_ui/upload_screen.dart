import 'dart:io';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:image_picker/image_picker.dart';
import '../dart_providers/video_provider.dart';
import '../dart_providers/auth_provider.dart';
import '../dart_providers/theme_provider.dart';

class UploadScreen extends ConsumerStatefulWidget {
  const UploadScreen({super.key});

  @override
  ConsumerState<UploadScreen> createState() => _UploadScreenState();
}

class _UploadScreenState extends ConsumerState<UploadScreen> {
  final _picker = ImagePicker();
  final _captionController = TextEditingController();
  final _hashtagsController = TextEditingController();
  final _musicController = TextEditingController();

  File? _selectedVideo;
  bool _isUploading = false;
  double _uploadProgress = 0.0;

  @override
  void dispose() {
    _captionController.dispose();
    _hashtagsController.dispose();
    _musicController.dispose();
    super.dispose();
  }

  Future<void> _pickVideoFromGallery() async {
    try {
      final XFile? video = await _picker.pickVideo(
        source: ImageSource.gallery,
        maxDuration: const Duration(minutes: 3),
      );

      if (video != null) {
        setState(() {
          _selectedVideo = File(video.path);
        });
      }
    } catch (e) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Gagal memilih video: ${e.toString()}')),
      );
    }
  }

  Future<void> _startUpload() async {
    if (_selectedVideo == null) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Pilih file video terlebih dahulu')),
      );
      return;
    }

    final currentUser = ref.read(authProvider).value;
    if (currentUser == null) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Anda harus masuk log terlebih dahulu')),
      );
      return;
    }

    setState(() {
      _isUploading = true;
      _uploadProgress = 0.1;
    });

    try {
      // Simulate real-time loading progression with dynamic micro-tasks
      for (int i = 2; i <= 10; i++) {
        await Future.delayed(const Duration(milliseconds: 250));
        if (!mounted) return;
        setState(() {
          _uploadProgress = i / 10.0;
        });
      }

      // Execute actual business logic upload task inside videoProvider state management
      await ref.read(videoProvider.notifier).uploadVideo(
            userId: currentUser.id,
            username: currentUser.username,
            userAvatarUrl: currentUser.avatarUrl,
            videoFile: _selectedVideo!,
            title: _captionController.text.trim().isEmpty ? 'My Video Vibe' : _captionController.text.trim(),
            musicTitle: _musicController.text.trim().isEmpty ? 'Original Audio' : _musicController.text.trim(),
            hashtags: _hashtagsController.text.trim(),
          );

      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text('Video berhasil diunggah dan dibagikan secara global!'),
            backgroundColor: Colors.green,
          ),
        );
        _resetForm();
      }
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Gagal upload video: ${e.toString()}')),
        );
      }
    } finally {
      if (mounted) {
        setState(() {
          _isUploading = false;
        });
      }
    }
  }

  void _resetForm() {
    setState(() {
      _selectedVideo = null;
      _captionController.clear();
      _hashtagsController.clear();
      _musicController.clear();
      _uploadProgress = 0.0;
    });
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: AppTheme.darkBackground,
      appBar: AppBar(
        title: const Text('Buat Vibe Baru'),
        actions: [
          if (_selectedVideo != null)
            IconButton(
              icon: const Icon(Icons.refresh_rounded, color: AppTheme.darkSecondary),
              onPressed: _resetForm,
            ),
        ],
      ),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(24),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            // Video Selection Area Card
            GestureDetector(
              onTap: _isUploading ? null : _pickVideoFromGallery,
              child: Container(
                height: 280,
                decoration: BoxDecoration(
                  color: AppTheme.darkSurface,
                  borderRadius: BorderRadius.circular(24),
                  border: Border.all(color: Colors.white10),
                ),
                child: _selectedVideo != null
                    ? Stack(
                        alignment: Alignment.center,
                        children: [
                          const Positioned.fill(
                            child: ClipRRect(
                              borderRadius: BorderRadius.all(Radius.circular(24)),
                              child: ColoredBox(color: Colors.black26),
                            ),
                          ),
                          Column(
                            mainAxisAlignment: MainAxisAlignment.center,
                            children: [
                              const Icon(
                                Icons.video_file_rounded,
                                size: 64,
                                color: AppTheme.darkSecondary,
                              ),
                              const SizedBox(height: 12),
                              Text(
                                _selectedVideo!.path.split('/').last,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold),
                              ),
                              const SizedBox(height: 6),
                              const Text(
                                'Sentuh untuk mengganti video',
                                style: TextStyle(color: AppTheme.darkTextSecondary, fontSize: 12),
                              )
                            ],
                          )
                        ],
                      )
                    : const Column(
                        mainAxisAlignment: MainAxisAlignment.center,
                        children: [
                          Icon(
                            Icons.video_library_rounded,
                            size: 64,
                            color: AppTheme.darkPrimary,
                          ),
                          SizedBox(height: 16),
                          Text(
                            'Pilih Video dari Galeri',
                            style: TextStyle(
                              fontSize: 18,
                              fontWeight: FontWeight.bold,
                              color: Colors.white,
                            ),
                          ),
                          SizedBox(height: 8),
                          Text(
                            'Mendukung format MP4, MOV, durasi maksimal 3 menit',
                            style: TextStyle(
                              fontSize: 12,
                              color: AppTheme.darkTextSecondary,
                            ),
                            textAlign: TextAlign.center,
                          ),
                        ],
                      ),
              ),
            ),
            const SizedBox(height: 24),

            // Metadata inputs
            TextFormField(
              controller: _captionController,
              enabled: !_isUploading,
              style: const TextStyle(color: Colors.white),
              maxLines: 3,
              decoration: InputDecoration(
                labelText: 'Tulis Caption...',
                labelStyle: const TextStyle(color: AppTheme.darkTextSecondary),
                alignLabelWithHint: true,
                filled: true,
                fillColor: AppTheme.darkSurface,
                border: OutlineInputBorder(borderRadius: BorderRadius.circular(16), borderSide: BorderSide.none),
              ),
            ),
            const SizedBox(height: 16),

            TextFormField(
              controller: _hashtagsController,
              enabled: !_isUploading,
              style: const TextStyle(color: Colors.white),
              decoration: InputDecoration(
                labelText: 'Hashtags (misal: #VibePositive, #Trending)',
                labelStyle: const TextStyle(color: AppTheme.darkTextSecondary),
                prefixIcon: const Icon(Icons.tag_rounded, color: AppTheme.darkSecondary),
                filled: true,
                fillColor: AppTheme.darkSurface,
                border: OutlineInputBorder(borderRadius: BorderRadius.circular(16), borderSide: BorderSide.none),
              ),
            ),
            const SizedBox(height: 16),

            TextFormField(
              controller: _musicController,
              enabled: !_isUploading,
              style: const TextStyle(color: Colors.white),
              decoration: InputDecoration(
                labelText: 'Judul Musik / Suara Latar',
                labelStyle: const TextStyle(color: AppTheme.darkTextSecondary),
                prefixIcon: const Icon(Icons.music_note_rounded, color: AppTheme.darkPrimary),
                filled: true,
                fillColor: AppTheme.darkSurface,
                border: OutlineInputBorder(borderRadius: BorderRadius.circular(16), borderSide: BorderSide.none),
              ),
            ),
            const SizedBox(height: 32),

            // Upload action button & Progress Indicator
            if (_isUploading) ...[
              LinearProgressIndicator(
                value: _uploadProgress,
                backgroundColor: Colors.white12,
                color: AppTheme.darkPrimary,
                borderRadius: BorderRadius.circular(10),
              ),
              const SizedBox(height: 12),
              Text(
                'Mengunggah berkas video... ${(uploadProgressValue)}%',
                textAlign: TextAlign.center,
                style: const TextStyle(color: AppTheme.darkSecondary, fontWeight: FontWeight.bold),
              ),
            ] else
              ElevatedButton.icon(
                onPressed: _startUpload,
                icon: const Icon(Icons.cloud_upload_rounded),
                label: const Text('UNGGAH SEKARANG', style: TextStyle(fontWeight: FontWeight.bold, letterSpacing: 1.0)),
                style: ElevatedButton.styleFrom(
                  padding: const EdgeInsets.symmetric(vertical: 16),
                  shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
                ),
              ),
          ],
        ),
      ),
    );
  }

  String get uploadProgressValue => (_uploadProgress * 100).toInt().toString();
}
