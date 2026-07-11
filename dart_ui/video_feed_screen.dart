import 'dart:io';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:video_player/video_player.dart';

import '../dart_models/video_model.dart';
import '../dart_services/video_cache_service.dart';
import '../dart_services/analytics_service.dart';
import '../dart_providers/video_provider.dart';
import '../dart_providers/user_provider.dart';
import '../dart_providers/auth_provider.dart';
import '../dart_providers/theme_provider.dart';
import 'comments_sheet.dart';

/// Full-screen vertical swipe video feed page matching short video standards.
class VideoFeedScreen extends ConsumerStatefulWidget {
  const VideoFeedScreen({super.key});

  @override
  ConsumerState<VideoFeedScreen> createState() => _VideoFeedScreenState();
}

class _VideoFeedScreenState extends ConsumerState<VideoFeedScreen> {
  late PageController _pageController;
  final VideoCacheService _cacheService = VideoCacheService();

  @override
  void initState() {
    super.initState();
    _pageController = PageController();
    
    // Log screen view event
    WidgetsBinding.instance.addPostFrameCallback((_) {
      ref.read(analyticsServiceProvider).logScreenView(screenName: 'Video Feed Screen');
    });
  }

  @override
  void dispose() {
    _pageController.dispose();
    super.dispose();
  }

  /// Proactively pre-cache the next upcoming video url in the queue
  void _preCacheUpcomingVideo(List<VideoModel> videos, int currentIndex) {
    if (currentIndex + 1 < videos.length) {
      final nextVideoUrl = videos[currentIndex + 1].videoUrl;
      _cacheService.preCacheVideo(nextVideoUrl);
    }
  }

  @override
  Widget build(BuildContext context) {
    final videoState = ref.watch(videoProvider);
    final themeMode = ref.watch(themeProvider);

    if (videoState.isLoading && videoState.videos.isEmpty) {
      return const Scaffold(
        backgroundColor: Colors.black,
        body: Center(
          child: CircularProgressIndicator(
            color: AppTheme.darkPrimary,
          ),
        ),
      );
    }

    if (videoState.errorMessage != null && videoState.videos.isEmpty) {
      return Scaffold(
        backgroundColor: Colors.black,
        body: Center(
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              const Icon(Icons.error_outline_rounded, size: 64, color: AppTheme.darkPrimary),
              const SizedBox(height: 16),
              Text(
                'Gagal memuat video: ${videoState.errorMessage}',
                style: const TextStyle(color: Colors.white),
                textAlign: TextAlign.center,
              ),
              const SizedBox(height: 16),
              ElevatedButton(
                onPressed: () => ref.read(videoProvider.notifier).fetchVideos(),
                child: const Text('Coba Lagi'),
              )
            ],
          ),
        ),
      );
    }

    final videos = videoState.videos;

    if (videos.isEmpty) {
      return const Scaffold(
        backgroundColor: Colors.black,
        body: Center(
          child: Text(
            'Tidak ada video yang tersedia saat ini.',
            style: TextStyle(color: Colors.white70),
          ),
        ),
      );
    }

    return Scaffold(
      backgroundColor: Colors.black,
      body: PageView.builder(
        controller: _pageController,
        scrollDirection: Axis.vertical,
        itemCount: videos.length,
        onPageChanged: (index) {
          _preCacheUpcomingVideo(videos, index);
        },
        itemBuilder: (context, index) {
          return VideoFeedItem(
            video: videos[index],
            isActive: true,
          );
        },
      ),
    );
  }
}

/// Dynamic player item that handles caching, controls, and double-tap hearts.
class VideoFeedItem extends ConsumerStatefulWidget {
  final VideoModel video;
  final bool isActive;

  const VideoFeedItem({
    super.key,
    required this.video,
    required this.isActive,
  });

  @override
  ConsumerState<VideoFeedItem> createState() => _VideoFeedItemState();
}

class _VideoFeedItemState extends ConsumerState<VideoFeedItem> with SingleTickerProviderStateMixin {
  VideoPlayerController? _controller;
  bool _isInitialized = false;
  bool _isLoading = true;
  bool _isPlaying = false;
  
  // Double tap hearts animation variables
  final List<Offset> _heartPositions = [];
  late AnimationController _spinningDiskController;

  @override
  void initState() {
    super.initState();
    _spinningDiskController = AnimationController(
      vsync: this,
      duration: const Duration(seconds: 4),
    )..repeat();
    
    _initializeVideo();
  }

  Future<void> _initializeVideo() async {
    if (!mounted) return;
    setState(() {
      _isLoading = true;
      _isInitialized = false;
    });

    try {
      // 1. Query custom cache service first for lightning performance
      final File? cachedFile = await VideoCacheService().getCachedVideoFile(widget.video.videoUrl);
      
      if (cachedFile != null) {
        _controller = VideoPlayerController.file(cachedFile);
      } else {
        // Fallback to streaming, but immediately schedule a cache download task
        _controller = VideoPlayerController.networkUrl(Uri.parse(widget.video.videoUrl));
        VideoCacheService().downloadAndCacheVideo(widget.video.videoUrl);
      }

      await _controller!.initialize();
      await _controller!.setLooping(true);
      
      if (mounted) {
        setState(() {
          _isInitialized = true;
          _isLoading = false;
        });

        if (widget.isActive) {
          _controller!.play();
          setState(() {
            _isPlaying = true;
          });
          // Log Video View Event to Firebase Analytics
          ref.read(analyticsServiceProvider).logVideoView(
            videoId: widget.video.id,
            title: widget.video.title,
            creatorId: widget.video.userId,
          );
        }
      }
    } catch (e) {
      if (mounted) {
        setState(() {
          _isLoading = false;
        });
      }
    }
  }

  @override
  void didUpdateWidget(VideoFeedItem oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (_controller != null && _isInitialized) {
      if (widget.isActive) {
        _controller!.play();
        _isPlaying = true;
      } else {
        _controller!.pause();
        _isPlaying = false;
      }
    }
  }

  @override
  void dispose() {
    _spinningDiskController.dispose();
    _controller?.dispose();
    super.dispose();
  }

  void _togglePlayPause() {
    if (_controller == null || !_isInitialized) return;
    
    setState(() {
      if (_controller!.value.isPlaying) {
        _controller!.pause();
        _isPlaying = false;
      } else {
        _controller!.play();
        _isPlaying = true;
      }
    });
  }

  void _handleDoubleTap(TapDragUpDetails details) {
    setState(() {
      _heartPositions.add(details.localPosition);
    });

    // Auto trigger like if not already liked
    if (!widget.video.isLiked) {
      _likeVideo();
    }
  }

  void _likeVideo() {
    final currentAuth = ref.read(authProvider).value;
    if (currentAuth != null) {
      // Call state notifier to update UI instantly (optimistic)
      ref.read(videoProvider.notifier).toggleLikeVideo(widget.video.id, currentAuth.id);
      
      // Log event to analytics
      ref.read(analyticsServiceProvider).logVideoLike(
        videoId: widget.video.id,
        creatorId: widget.video.userId,
        isLiked: !widget.video.isLiked,
      );
    }
  }

  void _shareVideo() {
    // Log sharing to analytics
    ref.read(analyticsServiceProvider).logVideoShare(
      videoId: widget.video.id,
      platform: 'In-App Share Dialog',
    );

    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: const Text('Menyiapkan tautan video untuk dibagikan...'),
        backgroundColor: AppTheme.darkSecondary,
        behavior: SnackBarBehavior.floating,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: _togglePlayPause,
      onDoubleTapWithDetails: _handleDoubleTap,
      child: Stack(
        fit: StackFit.expand,
        children: [
          // 1. The Video Player Canvas
          if (_isInitialized && _controller != null)
            Center(
              child: AspectRatio(
                aspectRatio: _controller!.value.aspectRatio,
                child: VideoPlayer(_controller!),
              ),
            )
          else
            const Center(
              child: CircularProgressIndicator(
                color: AppTheme.darkPrimary,
              ),
            ),

          // 2. Translucent Play/Pause Indicator Overlay
          if (!_isPlaying && _isInitialized)
            Center(
              child: Container(
                padding: const EdgeInsets.all(16),
                decoration: BoxDecoration(
                  color: Colors.black45,
                  borderRadius: BorderRadius.circular(50),
                ),
                child: const Icon(
                  Icons.play_arrow_rounded,
                  size: 60,
                  color: Colors.white,
                ),
              ),
            ),

          // 3. Right Sidebar Floating Interaction Bar (Likes, Comments, Shares)
          Positioned(
            right: 16,
            bottom: 100,
            child: Column(
              children: [
                // Creator Avatar & Follow Button
                Stack(
                  alignment: Alignment.bottomCenter,
                  children: [
                    Container(
                      margin: const EdgeInsets.only(bottom: 10),
                      padding: const EdgeInsets.all(2),
                      decoration: const BoxDecoration(
                        color: Colors.white,
                        shape: BoxShape.circle,
                      ),
                      child: CircleAvatar(
                        radius: 25,
                        backgroundImage: NetworkImage(widget.video.userAvatarUrl),
                      ),
                    ),
                    Positioned(
                      bottom: 0,
                      child: Container(
                        padding: const EdgeInsets.all(2),
                        decoration: const BoxDecoration(
                          color: AppTheme.darkPrimary,
                          shape: BoxShape.circle,
                        ),
                        child: const Icon(
                          Icons.add,
                          size: 16,
                          color: Colors.white,
                        ),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 20),

                // Likes action button
                IconButton(
                  onPressed: _likeVideo,
                  icon: Icon(
                    widget.video.isLiked ? Icons.favorite : Icons.favorite_border,
                    color: widget.video.isLiked ? AppTheme.darkPrimary : Colors.white,
                    size: 38,
                  ),
                ),
                Text(
                  widget.video.likesCount.toString(),
                  style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold, fontSize: 13),
                ),
                const SizedBox(height: 16),

                // Comments action button
                IconButton(
                  onPressed: () {
                    CommentsSheet.show(context, widget.video.id);
                  },
                  icon: const Icon(
                    Icons.comment_rounded,
                    color: Colors.white,
                    size: 36,
                  ),
                ),
                Text(
                  widget.video.commentsCount.toString(),
                  style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold, fontSize: 13),
                ),
                const SizedBox(height: 16),

                // Share action button
                IconButton(
                  onPressed: _shareVideo,
                  icon: const Icon(
                    Icons.reply_rounded,
                    color: Colors.white,
                    size: 36,
                  ),
                ),
                Text(
                  widget.video.sharesCount.toString(),
                  style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold, fontSize: 13),
                ),
                const SizedBox(height: 24),

                // Spinning Music Record Wheel
                RotationTransition(
                  turns: _spinningDiskController,
                  child: Container(
                    padding: const EdgeInsets.all(6),
                    decoration: const BoxDecoration(
                      color: Colors.black87,
                      shape: BoxShape.circle,
                    ),
                    child: const Icon(
                      Icons.music_note_rounded,
                      color: AppTheme.darkSecondary,
                      size: 24,
                    ),
                  ),
                ),
              ],
            ),
          ),

          // 4. Bottom-Left Information Overlay (Title, Description, Hashtags, Music)
          Positioned(
            left: 16,
            bottom: 30,
            right: 100,
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(
                  '@${widget.video.username}',
                  style: const TextStyle(
                    color: Colors.white,
                    fontWeight: FontWeight.bold,
                    fontSize: 16,
                    letterSpacing: 0.2,
                  ),
                ),
                const SizedBox(height: 8),
                Text(
                  widget.video.title,
                  style: const TextStyle(
                    color: Colors.white,
                    fontSize: 14,
                  ),
                  maxLines: 2,
                  overflow: TextOverflow.ellipsis,
                ),
                if (widget.video.hashtags.isNotEmpty) ...[
                  const SizedBox(height: 4),
                  Text(
                    widget.video.hashtags,
                    style: const TextStyle(
                      color: AppTheme.darkSecondary,
                      fontWeight: FontWeight.bold,
                      fontSize: 14,
                    ),
                  ),
                ],
                const SizedBox(height: 12),
                Row(
                  children: [
                    const Icon(
                      Icons.music_note_rounded,
                      color: Colors.white70,
                      size: 16,
                    ),
                    const SizedBox(width: 6),
                    Expanded(
                      child: Text(
                        widget.video.musicTitle,
                        style: const TextStyle(
                          color: Colors.white70,
                          fontSize: 13,
                        ),
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),

          // 5. Double tap flying hearts visual animations
          ..._heartPositions.map((pos) => Positioned(
                left: pos.dx - 40,
                top: pos.dy - 40,
                child: CustomHeartPop(
                  key: UniqueKey(),
                  onComplete: () {
                    setState(() {
                      _heartPositions.remove(pos);
                    });
                  },
                ),
              )),
        ],
      ),
    );
  }
}

/// A short self-destructive animation widget for beautiful flying hearts on double tap.
class CustomHeartPop extends StatefulWidget {
  final VoidCallback onComplete;

  const CustomHeartPop({super.key, required this.onComplete});

  @override
  State<CustomHeartPop> createState() => _CustomHeartPopState();
}

class _CustomHeartPopState extends State<CustomHeartPop> with SingleTickerProviderStateMixin {
  late AnimationController _animController;
  late Animation<double> _scaleAnimation;
  late Animation<double> _opacityAnimation;

  @override
  void initState() {
    super.initState();
    _animController = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 600),
    );

    _scaleAnimation = TweenSequence<double>([
      TweenSequenceItem(tween: Tween<double>(begin: 0.0, end: 1.2), weight: 40),
      TweenSequenceItem(tween: Tween<double>(begin: 1.2, end: 1.0), weight: 30),
      TweenSequenceItem(tween: Tween<double>(begin: 1.0, end: 0.0), weight: 30),
    ]).animate(_animController);

    _opacityAnimation = Tween<double>(begin: 1.0, end: 0.0).animate(
      CurvedAnimation(
        parent: _animController,
        curve: const Interval(0.7, 1.0),
      ),
    );

    _animController.forward().then((_) => widget.onComplete());
  }

  @override
  void dispose() {
    _animController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return AnimatedBuilder(
      animation: _animController,
      builder: (context, child) {
        return Transform.scale(
          scale: _scaleAnimation.value,
          child: Opacity(
            opacity: _opacityAnimation.value,
            child: const Icon(
              Icons.favorite,
              color: AppTheme.darkPrimary,
              size: 80,
              shadows: [
                Shadow(color: Colors.black54, blurRadius: 10, offset: Offset(2, 2)),
              ],
            ),
          ),
        );
      },
    );
  }
}
